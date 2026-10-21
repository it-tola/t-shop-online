package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.tola.rupp.kh.store.SkinCareStore.Repository.AuditRepository;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.AuditLog;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.BaseEntity;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.AuditActions;
import com.tola.rupp.kh.store.SkinCareStore.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.Temporal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl {
    private final AuditRepository auditRepository;
    private final ObjectMapper objectMapper;
    private final SecurityUtil securityUtil;
    private final ObjectMapper auditObjectMapper = createAuditObjectMapper();

    private static ObjectMapper createAuditObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getMyAuditLogs(Pageable pageable) {
        UUID currentUserId = securityUtil.getUserId();
        if (currentUserId != null) {
            return auditRepository.findByUserIdOrderByCreatedAtDesc(currentUserId, pageable);
        }
        String currentUserName = securityUtil.getUsername();
        if (currentUserName != null && !"SYSTEM".equalsIgnoreCase(currentUserName)) {
            return auditRepository.findByUserNameOrderByCreatedAtDesc(currentUserName, pageable);
        }
        return Page.empty(pageable);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAllAuditLogs(Pageable pageable) {
        return auditRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> getAuditLogsByModule(String module, Pageable pageable) {
        return auditRepository.findByModule(module, pageable);
    }

    public void save(AuditActions auditActions, String module, String description, Object oldData, Object newData, Object result) {
        saveWithArgs(auditActions, module, description, oldData, newData, result, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveWithArgs(AuditActions auditActions, String module, String description, Object oldData, Object newData, Object result, Object[] args) {
        try {
            UUID userId = securityUtil.getUserId();
            String userName = securityUtil.getUsername();

            UUID entityId = extractEntityId(result);
            if (entityId == null && args != null) {
                entityId = extractEntityIdFromArgs(args);
            }

            // For Auth/Register/Login actions when SecurityContext is not yet populated
            if (userId == null) {
                if (entityId != null && isAuthModule(module)) {
                    userId = entityId;
                } else if (result != null) {
                    userId = extractUserId(result);
                }
            }

            // If username is SYSTEM, try to extract real username from result or newData
            if ("SYSTEM".equalsIgnoreCase(userName)) {
                String extractedName = extractUserName(result != null ? result : newData);
                if (extractedName != null && !extractedName.isBlank()) {
                    userName = extractedName;
                }
            }

            AuditLog auditLog = AuditLog.builder()
                    .userName(userName)
                    .userId(userId)
                    .auditActions(auditActions)
                    .module(module)
                    .description(description)
                    .entityId(entityId)
                    .newData(toJson(newData))
                    .oldData(toJson(oldData))
                    .createdAt(LocalDateTime.now())
                    .build();
            auditRepository.saveAndFlush(auditLog);
        } catch (Exception e) {
            log.error("Error saving audit log", e);
        }
    }

    private boolean isAuthModule(String module) {
        if (module == null) return false;
        String m = module.toUpperCase();
        return m.contains("AUTH") || m.contains("REGISTER") || m.contains("LOGIN") || m.contains("OTP");
    }

    private String toJson(Object data) {
        if (data == null) {
            return null;
        }
        if (data instanceof String str) {
            str = str.trim();
            if ((str.startsWith("{") && str.endsWith("}")) || (str.startsWith("[") && str.endsWith("]"))) {
                return str;
            }
            try {
                return auditObjectMapper.writeValueAsString(str);
            } catch (Exception e) {
                return "{}";
            }
        }
        // 1. Try direct serialization with auditObjectMapper
        try {
            return auditObjectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.debug("Direct audit JSON serialization failed ({}), extracting properties safely", e.getMessage());
        }

        // 2. Safe property extraction for JPA entities / proxies / circular references
        try {
            Map<String, Object> props = extractSimpleProperties(data);
            return auditObjectMapper.writeValueAsString(props);
        } catch (Exception e) {
            log.warn("Property extraction for audit JSON failed: {}", e.getMessage());
        }

        // 3. Fallback guaranteed to be valid JSON
        try {
            Map<String, String> fallback = Map.of(
                    "type", data.getClass().getSimpleName(),
                    "summary", String.valueOf(data)
            );
            return auditObjectMapper.writeValueAsString(fallback);
        } catch (Exception e) {
            return "{}";
        }
    }

    private Map<String, Object> extractSimpleProperties(Object obj) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (obj == null) return map;
        for (Method method : obj.getClass().getMethods()) {
            if (method.getParameterCount() == 0 && method.getName().startsWith("get") && !"getClass".equals(method.getName())) {
                String name = method.getName().substring(3);
                if (name.isEmpty()) continue;
                String propName = Character.toLowerCase(name.charAt(0)) + name.substring(1);
                try {
                    Object val = method.invoke(obj);
                    if (val == null) {
                        map.put(propName, null);
                    } else if (val instanceof Number || val instanceof String || val instanceof Boolean ||
                               val instanceof UUID || val instanceof Temporal) {
                        map.put(propName, val);
                    } else if (val instanceof Enum<?> e) {
                        map.put(propName, e.name());
                    } else if (val instanceof BaseEntity) {
                        try {
                            Method getId = val.getClass().getMethod("getId");
                            map.put(propName + "Id", getId.invoke(val));
                        } catch (Exception ignored) {
                            map.put(propName, val.getClass().getSimpleName());
                        }
                    } else if (val instanceof Collection<?> col) {
                        map.put(propName + "Count", col.size());
                    }
                } catch (Exception ignored) {}
            }
        }
        return map;
    }

    private UUID extractEntityId(Object result) {
        if (result == null) {
            return null;
        }
        if (result instanceof UUID uuid) {
            return uuid;
        }
        if (result instanceof List<?> list && !list.isEmpty()) {
            return extractEntityId(list.get(0));
        }
        try {
            Method getId = result.getClass().getMethod("getId");
            Object id = getId.invoke(result);
            return id instanceof UUID uuid ? uuid : null;
        } catch (Exception ignored) {
        }
        try {
            Method getUserId = result.getClass().getMethod("getUserId");
            Object id = getUserId.invoke(result);
            return id instanceof UUID uuid ? uuid : null;
        } catch (Exception ignored) {
        }
        return null;
    }

    private UUID extractEntityIdFromArgs(Object[] args) {
        if (args == null) return null;
        for (Object arg : args) {
            if (arg instanceof UUID uuid) {
                return uuid;
            }
            UUID extracted = extractEntityId(arg);
            if (extracted != null) {
                return extracted;
            }
        }
        return null;
    }

    private UUID extractUserId(Object data) {
        if (data == null) return null;
        try {
            Method getUserId = data.getClass().getMethod("getUserId");
            Object uid = getUserId.invoke(data);
            if (uid instanceof UUID uuid) return uuid;
        } catch (Exception ignored) {}
        try {
            Method getId = data.getClass().getMethod("getId");
            Object id = getId.invoke(data);
            if (id instanceof UUID uuid) return uuid;
        } catch (Exception ignored) {}
        return null;
    }

    private String extractUserName(Object data) {
        if (data == null) return null;
        if (data instanceof Map<?, ?> map) {
            if (map.containsKey("email")) return String.valueOf(map.get("email"));
            if (map.containsKey("phoneNumber")) return String.valueOf(map.get("phoneNumber"));
            if (map.containsKey("username")) return String.valueOf(map.get("username"));
        }
        try {
            Method getEmail = data.getClass().getMethod("getEmail");
            Object email = getEmail.invoke(data);
            if (email != null) return email.toString();
        } catch (Exception ignored) {}
        try {
            Method getPhoneNumber = data.getClass().getMethod("getPhoneNumber");
            Object phone = getPhoneNumber.invoke(data);
            if (phone != null) return phone.toString();
        } catch (Exception ignored) {}
        try {
            Method getUsername = data.getClass().getMethod("getUsername");
            Object un = getUsername.invoke(data);
            if (un != null) return un.toString();
        } catch (Exception ignored) {}
        return null;
    }
}

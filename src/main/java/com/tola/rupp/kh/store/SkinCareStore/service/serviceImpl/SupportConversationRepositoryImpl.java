package com.tola.rupp.kh.store.SkinCareStore.service.serviceImpl;

import com.tola.rupp.kh.store.SkinCareStore.Repository.SupportConversationRepositoryCustom;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.SupportConversation;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.User;
import com.tola.rupp.kh.store.SkinCareStore.common.enums.SupportStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaUpdate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class SupportConversationRepositoryImpl implements SupportConversationRepositoryCustom {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public int tryClaim(UUID conversationId, User admin, SupportStatus status, LocalDateTime now) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaUpdate<SupportConversation> update = cb.createCriteriaUpdate(SupportConversation.class);
        Root<SupportConversation> root = update.from(SupportConversation.class);

        update.set(root.<User>get("assignedAdmin"), admin)
              .set(root.<SupportStatus>get("status"), status)
              .set(root.<LocalDateTime>get("claimedAt"), now)
              .where(
                  cb.equal(root.get("conversationId"), conversationId),
                  cb.isNull(root.get("assignedAdmin"))   // only succeeds if still unclaimed
              );

        em.flush();                                   // write pending changes first
        int updated = em.createQuery(update).executeUpdate();
        em.clear();                                   // avoid stale cached entity on re-read
        return updated;
    }
}
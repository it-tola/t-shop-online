package com.it_tola.tola_store.common.entity;


import com.it_tola.tola_store.common.enums.Role;
import com.it_tola.tola_store.common.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;

@Entity
@Table(name = "tbl_users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User extends BaseEntity implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_id")
    private UUID id;

    @Column(nullable = false, unique = true,length = 50,name = "email")
    private String email;

    @Column(unique = true,length = 50,name = "phone_number")
    private String phoneNumber;

    @Column(name = "password")
    private String password;

    @Column(nullable = false,length = 40,name = "first_name")
    private String firstName;

    @Column(length = 40,name = "last_name")
    private String lastName;

    @Column(length = 40,name = "gender")
    private String gender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,name = "user_status")
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_name")
    private Role role;

    @Column(name = "support_chat_enabled", nullable = false, columnDefinition = "boolean default true")
    @Builder.Default
    private boolean supportChatEnabled = true;

    @Column(name = "avatar")
    private String avatar;

    @Column(name = "provider")
    private String provider;

    @Column(name = "provider_id")
    private String providerId;

    @Column(name = "ip_address", length = 100)
    private String ipAddress;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    private List<Addresses> addresses = new ArrayList<>();

    @Column(name = "device_name", length = 255)
    private String deviceName;

    public void setIpAddress(String ipAddress) {
        if (ipAddress != null && ipAddress.length() > 100) {
            this.ipAddress = ipAddress.substring(0, 100);
        } else {
            this.ipAddress = ipAddress;
        }
    }

    public void setDeviceName(String deviceName) {
        if (deviceName != null && deviceName.length() > 255) {
            this.deviceName = deviceName.substring(0, 255);
        } else {
            this.deviceName = deviceName;
        }
    }

    @Override
    public @NonNull Collection<? extends GrantedAuthority> getAuthorities() {

        return List.of(new SimpleGrantedAuthority(role.name()));

    }

    @Override
    @NullMarked
    public String getUsername() {

        return phoneNumber != null ? phoneNumber : email;
    }

    @Override
    public boolean isAccountNonExpired() {

        return UserDetails.super.isAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {

        return UserDetails.super.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {

        return UserDetails.super.isCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }
}

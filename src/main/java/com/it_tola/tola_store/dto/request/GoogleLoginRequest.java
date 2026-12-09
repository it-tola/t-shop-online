
package com.it_tola.tola_store.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class GoogleLoginRequest {

    @JsonAlias("idToken")
    private String token;

    private String credential;

    public String getToken() {
        if (token != null && !token.isBlank()) {
            return token;
        }
        return credential;
    }
}

package com.ecommerce.security.oauth2;

import com.ecommerce.model.entity.Role;
import com.ecommerce.model.entity.User;
import com.ecommerce.repository.RoleRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) {

        OAuth2User oauthUser = super.loadUser(userRequest);

        String email = oauthUser.getAttribute("email");

        // GitHub may not send email
        if (email == null) {
            String login = oauthUser.getAttribute("login");
            email = login + "@github.com";
        }

        String finalEmail = email;

        userRepository.findByEmail(finalEmail).orElseGet(() -> {

            User user = new User();
            user.setEmail(finalEmail);
            user.setTenantId("tenant1");
            user.setVerified(true); // OAuth users are auto verified
            user.setPassword(passwordEncoder.encode("oauth2_user_password"));

            // ✅ Attach ROLE_CUSTOMER from DB
            Role roleCustomer = roleRepository
                    .findByName("ROLE_CUSTOMER")
                    .orElseThrow(() -> new RuntimeException("ROLE_CUSTOMER not found in DB"));

            user.getRoles().add(roleCustomer);

            return userRepository.save(user);
        });

        return oauthUser;
    }
}
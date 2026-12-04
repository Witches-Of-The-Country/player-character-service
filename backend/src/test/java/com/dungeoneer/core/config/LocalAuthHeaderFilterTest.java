package com.dungeoneer.core.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

import static org.assertj.core.api.Assertions.assertThat;

class LocalAuthHeaderFilterTest {

    @Test
    @DisplayName("LocalAuthHeaderFilter is restricted strictly to dev and local profiles")
    void isRestrictedToDevAndLocalProfiles() {
        Profile profileAnnotation = LocalAuthHeaderFilter.class.getAnnotation(Profile.class);

        assertThat(profileAnnotation).isNotNull();
        assertThat(profileAnnotation.value()).containsExactlyInAnyOrder("dev", "local");
    }
}

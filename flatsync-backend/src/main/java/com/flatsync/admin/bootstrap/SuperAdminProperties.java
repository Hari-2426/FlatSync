package com.flatsync.admin.bootstrap;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.super-admin")
@Getter
@Setter
public class SuperAdminProperties {
    private boolean enabled = false;
    private String name = "";
    private String email = "";
    private String password = "";
}

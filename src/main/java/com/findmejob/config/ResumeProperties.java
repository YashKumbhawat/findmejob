package com.findmejob.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "resume")
public record ResumeProperties(
        String uploadDir,
        String skillsDictionary
) {
}

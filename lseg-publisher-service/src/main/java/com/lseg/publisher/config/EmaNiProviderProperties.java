package com.lseg.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * EMA Non-Interactive Provider settings. Use either {@code config-path} (EmaConfig.xml) or programmatic
 * {@code host} / credentials as required by your RTDS / ADS administrator.
 */
@ConfigurationProperties(prefix = "lseg.ema.ni")
public class EmaNiProviderProperties {

    /**
     * Path to EmaConfig.xml (absolute or classpath). When set, overrides programmatic host/user/password.
     */
    private String configPath;

    /**
     * ADS / infrastructure host, e.g. {@code hostname:14002}.
     */
    private String host;

    private String username;
    private String password;
    private String position;
    private String applicationId;

    /**
     * Service name provisioned on RTDS (tutorial default {@code NI_PUB}).
     */
    private String serviceName = "NI_PUB";

    /**
     * Item name (RIC) pattern; {@code {basket}} is replaced with {@link com.lseg.publisher.domain.BasketPriceMessage#basketName()}.
     */
    private String itemNameTemplate = "{basket}";

    public String getConfigPath() {
        return configPath;
    }

    public void setConfigPath(String configPath) {
        this.configPath = configPath;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getItemNameTemplate() {
        return itemNameTemplate;
    }

    public void setItemNameTemplate(String itemNameTemplate) {
        this.itemNameTemplate = itemNameTemplate;
    }

    public String resolveItemName(String basketName) {
        return itemNameTemplate.replace("{basket}", basketName);
    }
}

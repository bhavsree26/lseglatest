package com.lseg.publisher.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * EMA {@link com.refinitiv.ema.access.OmmConsumer} settings for chain read / market-data subscription.
 * Independent of {@link EmaNiProviderProperties} so you can connect to a different service (e.g. ELEKTRON_DD).
 *
 * <p>Production checklist:
 * <ul>
 *   <li>Credentials and host only from secrets / env — never commit {@code EmaConfig.xml} with passwords.</li>
 *   <li>Confirm {@code service-name} with infrastructure (often not the same as NI provider {@code NI_PUB}).</li>
 *   <li>Set {@code chain-read-timeout} above worst-case multipage chain latency for your universe.</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "lseg.ema.consumer")
public class EmaConsumerProperties {

    private boolean enabled;

    /**
     * Path to EmaConfig.xml (absolute or classpath). When set, used with {@link com.refinitiv.ema.access.EmaFactory#createOmmConsumerConfig(String)}.
     */
    private String configPath;

    private String host;
    private String username;
    private String password;
    private String position;
    private String applicationId;

    /**
     * Service name for chain requests (common default {@code ELEKTRON_DD}; confirm with your infrastructure).
     */
    private String serviceName = "ELEKTRON_DD";

    /**
     * Default timeout for {@link com.lseg.publisher.lseg.LsegChainReader#readConstituentRics(String)}.
     */
    private Duration chainReadTimeout = Duration.ofSeconds(30);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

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

    public Duration getChainReadTimeout() {
        return chainReadTimeout;
    }

    public void setChainReadTimeout(Duration chainReadTimeout) {
        this.chainReadTimeout = chainReadTimeout;
    }
}

package com.veteroch4k.gateway_service.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.support.ipresolver.XForwardedRemoteAddressResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.security.Principal;

@Configuration
public class RateLimiterConfig {
    private static final XForwardedRemoteAddressResolver ADDRESS_RESOLVER =
            XForwardedRemoteAddressResolver.maxTrustedIndex(1);
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> exchange.getPrincipal()
                .map(Principal::getName)
                .switchIfEmpty(Mono.fromSupplier(() -> resolveKey(exchange)));
    }
    private String resolveKey(ServerWebExchange exchange) {
        InetSocketAddress remote = ADDRESS_RESOLVER.resolve(exchange);
        if (remote != null && remote.getAddress() != null) {
            return remote.getAddress().getHostAddress();
        }
        return "unknown";
    }
}
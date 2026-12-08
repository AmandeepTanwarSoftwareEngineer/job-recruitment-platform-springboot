package com.achal.jobportal.application.client;

import com.achal.jobportal.security.CurrentUserProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

// Builds JobClient and CandidateClient. The URLs come from application.properties
// (in Docker: http://job-service:8083 and http://candidate-service:8082).
@Configuration
public class ServiceClientsConfig {

    @Bean
    public JobClient jobClient(@Value("${services.job.url}") String url, CurrentUserProvider currentUserProvider) {
        return create(url, JobClient.class, currentUserProvider);
    }

    @Bean
    public CandidateClient candidateClient(@Value("${services.candidate.url}") String url,
                                           CurrentUserProvider currentUserProvider) {
        return create(url, CandidateClient.class, currentUserProvider);
    }

    private static <T> T create(String baseUrl, Class<T> type, CurrentUserProvider currentUserProvider) {
        // Give up quickly if the other service is down, instead of making the user wait.
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(2));
        timeouts.setReadTimeout(Duration.ofSeconds(5));

        RestClient restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(timeouts)
                // Forward the logged-in user's token, so the other service knows who is asking.
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setBearerAuth(currentUserProvider.getCurrentToken());
                    return execution.execute(request, body);
                })
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build().createClient(type);
    }
}

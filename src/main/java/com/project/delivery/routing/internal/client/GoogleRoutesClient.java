package com.project.delivery.routing.internal.client;

import com.project.delivery.core.exception.RoutingProviderException;
import com.project.delivery.routing.api.dto.request.GoogleComputeRoutesRequest;
import com.project.delivery.routing.api.dto.response.GoogleComputeRoutesResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import static com.project.delivery.core.constant.BaseConstant.COMPUTE_ROUTES_PATH;
import static com.project.delivery.core.constant.BaseConstant.ROUTE_FIELD_MASK;

@Component
@RequiredArgsConstructor
public class GoogleRoutesClient {

    @Qualifier("googleRoutesRestClient")
    private final RestClient restClient;

    public GoogleComputeRoutesResponse computeRoutes(GoogleComputeRoutesRequest request) {
        try {
            GoogleComputeRoutesResponse response = restClient.post()
                    .uri(COMPUTE_ROUTES_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Goog-FieldMask", ROUTE_FIELD_MASK)
                    .body(request)
                    .retrieve()
                    .body(GoogleComputeRoutesResponse.class);

            if (response == null) {
                throw new RoutingProviderException("Google Routes returned an empty response");
            }

            return response;
        } catch (RoutingProviderException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw new RoutingProviderException(
                    "Google Routes request failed with status=" + exception.getStatusCode().value(),
                    exception
            );
        } catch (ResourceAccessException exception) {
            throw new RoutingProviderException(
                    "Google Routes connection or timeout error",
                    exception
            );
        } catch (RestClientException exception) {
            throw new RoutingProviderException(
                    "Google Routes request failed",
                    exception
            );
        }
    }
}
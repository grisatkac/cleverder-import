package com.cleverdev.importapp.client;

import com.cleverdev.importapp.dto.OldSystemClient;
import com.cleverdev.importapp.dto.OldSystemNote;
import com.cleverdev.importapp.dto.NotesRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.ResourceAccessException;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component
public class OldSystemApiClient {
    
    private static final Logger logger = LoggerFactory.getLogger(OldSystemApiClient.class);
    
    private final RestTemplate restTemplate;
    private final String baseUrl;
    private final int timeout;
    
    public OldSystemApiClient(
            @Value("${old-system.api.base-url}") String baseUrl,
            @Value("${old-system.api.timeout}") int timeout) {
        this.restTemplate = new RestTemplate();
        this.baseUrl = baseUrl;
        this.timeout = timeout;
    }
    
    /**
     * Get all clients from the Old System
     * @return List of clients
     * @throws ResourceAccessException if the API is not accessible
     */
    public List<OldSystemClient> getAllClients() {
        try {
            logger.debug("Fetching all clients from Old System API");
            
            String url = baseUrl + "/clients";
            HttpHeaders headers = createHeaders();
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(Collections.emptyMap(), headers);
            
            ResponseEntity<List<OldSystemClient>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<List<OldSystemClient>>() {}
            );
            
            List<OldSystemClient> clients = response.getBody();
            logger.info("Successfully fetched {} clients from Old System", clients != null ? clients.size() : 0);
            
            return clients != null ? clients : Collections.emptyList();
            
        } catch (Exception e) {
            logger.error("Failed to fetch clients from Old System API: {}", e.getMessage(), e);
            throw new ResourceAccessException("Failed to fetch clients from Old System: " + e.getMessage());
        }
    }
    
    /**
     * Get all notes for a specific client from the Old System
     * @param agency the agency
     * @param dateFrom start date for filtering
     * @param dateTo end date for filtering
     * @param clientGuid the client GUID
     * @return List of notes for the client
     * @throws ResourceAccessException if the API is not accessible
     */
    public List<OldSystemNote> getClientNotes(String agency, String dateFrom, String dateTo, String clientGuid) {
        try {
            logger.debug("Fetching notes for client {} from Old System API", clientGuid);
            
            String url = baseUrl + "/notes";
            NotesRequest requestBody = new NotesRequest(agency, dateFrom, dateTo, clientGuid);
            HttpHeaders headers = createHeaders();
            HttpEntity<NotesRequest> request = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<List<OldSystemNote>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<List<OldSystemNote>>() {}
            );
            
            List<OldSystemNote> notes = response.getBody();
            logger.info("Successfully fetched {} notes for client {} from Old System", 
                    notes != null ? notes.size() : 0, clientGuid);
            
            return notes != null ? notes : Collections.emptyList();
            
        } catch (Exception e) {
            logger.error("Failed to fetch notes for client {} from Old System API: {}", clientGuid, e.getMessage(), e);
            throw new ResourceAccessException("Failed to fetch notes for client " + clientGuid + ": " + e.getMessage());
        }
    }
    
    /**
     * Create HTTP headers for API requests
     * @return HttpHeaders with appropriate content type
     */
    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}

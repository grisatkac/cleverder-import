package com.cleverdev.importapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotesRequest {
    
    @JsonProperty("agency")
    private String agency;
    
    @JsonProperty("dateFrom")
    private String dateFrom;
    
    @JsonProperty("dateTo")
    private String dateTo;
    
    @JsonProperty("clientGuid")
    private String clientGuid;
}

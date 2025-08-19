package com.cleverdev.importapp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OldSystemNote {
    
    @JsonProperty("comments")
    private String comments;
    
    @JsonProperty("guid")
    private String guid;
    
    @JsonProperty("modifiedDateTime")
    private LocalDateTime modifiedDateTime;
    
    @JsonProperty("loggedUser")
    private String loggedUser;
}

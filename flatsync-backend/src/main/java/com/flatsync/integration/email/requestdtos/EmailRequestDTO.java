package com.flatsync.integration.email.requestdtos;

import com.flatsync.integration.email.enums.EmailTemplateType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailRequestDTO {

    private String to;
    private String subject;
    private EmailTemplateType templateType;
    private Map<String, Object> variables;
}

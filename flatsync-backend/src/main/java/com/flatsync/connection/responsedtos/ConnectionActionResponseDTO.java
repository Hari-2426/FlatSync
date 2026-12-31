package com.flatsync.connection.responsedtos;

import com.flatsync.connection.enums.ConnectionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionActionResponseDTO {
    private UUID requestId;
    private ConnectionStatus status;
    private String message;
}

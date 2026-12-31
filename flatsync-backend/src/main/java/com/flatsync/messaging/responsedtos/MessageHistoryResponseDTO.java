package com.flatsync.messaging.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageHistoryResponseDTO {
    private List<MessageResponseDTO> items;
    private boolean hasMoreBefore;
    private Long oldestSequence;
    private Long newestSequence;
    private Long myLastReadSequence;
    private Long peerLastReadSequence;
    private Long peerLastDeliveredSequence;
}

package com.flatsync.integration.fileupload.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoredFileDTO {

    private String fileKey;
    private String contentType;
    private long sizeBytes;
}

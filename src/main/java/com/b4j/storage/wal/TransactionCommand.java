package com.b4j.storage.wal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionCommand {
    private Operation op;
    private UUID id;
    private String label;
    private UUID fromId;
    private UUID toId;
    private String key;
    private  Object value;
}

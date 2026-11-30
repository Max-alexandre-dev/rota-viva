package com.equipe404.rotaviva.core.operations.dto;

import com.equipe404.rotaviva.core.operations.entity.ProcessedOperation;

public record OperationStart<T>(ProcessedOperation operation, OperationResult<T> replay) {

    public static <T> OperationStart<T> started(ProcessedOperation operation) {
        return new OperationStart<>(operation, null);
    }

    public static <T> OperationStart<T> replayed(OperationResult<T> replay) {
        return new OperationStart<>(null, replay);
    }

    public boolean isReplay() {
        return replay != null;
    }
}

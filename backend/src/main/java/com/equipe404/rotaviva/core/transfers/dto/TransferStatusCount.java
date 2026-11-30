package com.equipe404.rotaviva.core.transfers.dto;

import com.equipe404.rotaviva.core.transfers.enums.TransferStatus;

public record TransferStatusCount(TransferStatus status, Long count) {
}

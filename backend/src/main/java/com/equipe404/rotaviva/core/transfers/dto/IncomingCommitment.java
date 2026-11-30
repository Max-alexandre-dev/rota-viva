package com.equipe404.rotaviva.core.transfers.dto;

import java.util.UUID;

public record IncomingCommitment(UUID destinationCenterId, UUID resourceId, Long quantity) {
}

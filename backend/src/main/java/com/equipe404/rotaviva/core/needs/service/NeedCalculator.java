package com.equipe404.rotaviva.core.needs.service;

import com.equipe404.rotaviva.core.needs.dto.NeedIndicators;
import org.springframework.stereotype.Component;

@Component
public class NeedCalculator {

    public NeedIndicators calculate(int onHand, int reserved, int committedIncoming, int target, int minimumReserve) {
        long free = (long) onHand - reserved;
        return new NeedIndicators(
                onHand,
                reserved,
                committedIncoming,
                clamp(free - minimumReserve),
                clamp((long) target - onHand),
                clamp((long) target - onHand - committedIncoming),
                free < minimumReserve);
    }

    private static int clamp(long value) {
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }
}

package com.Aniverse.Common.dto.hospital;

import java.time.OffsetDateTime;

public record HospitalReservationRequest(Long hospitalId, String purpose, OffsetDateTime requestedAt, String memo) {}

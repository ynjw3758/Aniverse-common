package com.Aniverse.Common.dto.hospital;

import java.time.OffsetDateTime;

public record HospitalReservationUpdateRequest(Long version, OffsetDateTime requestedAt, String memo) {}

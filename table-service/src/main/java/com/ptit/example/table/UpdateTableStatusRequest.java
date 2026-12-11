package com.ptit.example.table;

import jakarta.validation.constraints.NotNull;

public record UpdateTableStatusRequest(@NotNull TableStatus status) {
}

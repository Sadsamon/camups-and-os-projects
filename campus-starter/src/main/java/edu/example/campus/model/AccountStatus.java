package edu.example.campus.model;

/**
 * ACTIVE   can sign in.
 * PENDING  teacher sign-up waiting for the headmaster's decision.
 * REJECTED sign-up refused by the headmaster.
 * DISABLED switched off by the headmaster.
 */
public enum AccountStatus { ACTIVE, PENDING, REJECTED, DISABLED }

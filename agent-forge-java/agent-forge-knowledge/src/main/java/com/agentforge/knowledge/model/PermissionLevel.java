package com.agentforge.knowledge.model;

/**
 * Knowledge permission levels for output safety.
 *
 * PUBLIC   — can be cited directly to the customer
 * INTERNAL — can be used for reasoning, must be rewritten before output
 * SECRET   — reasoning only, never output to the customer
 */
public enum PermissionLevel {
    PUBLIC,
    INTERNAL,
    SECRET
}

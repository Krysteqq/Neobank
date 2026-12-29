package io.github.krysteq.neobank.ledger;

public class InvalidEntriesRequest extends RuntimeException {
    public InvalidEntriesRequest() {

        super("Entries must number at least 2 and sum to 0");
    }
}

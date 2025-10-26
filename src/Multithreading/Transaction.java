package Multithreading;

public abstract class Transaction {
    protected final int transactionId;
    protected final String type;

    public Transaction(int transactionId, String type) {
        this.transactionId = transactionId;
        this.type = type;
    }

    public abstract void process(Bank bank) throws Exception;

    public int getTransactionId() { return transactionId; }
    public String getType() { return type; }
}

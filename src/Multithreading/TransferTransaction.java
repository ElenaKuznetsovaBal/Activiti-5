package Multithreading;

public class TransferTransaction extends Transaction {
    private final int senderId;
    private final int receiverId;
    private final double amount;

    public TransferTransaction(int transactionId, int senderId, int receiverId, double amount) {
        super(transactionId, "TRANSFER");
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.amount = amount;
    }

    @Override
    public void process(Bank bank) throws Exception {
        bank.transferFunds(senderId, receiverId, amount);
    }

    @Override
    public String toString() {
        return String.format("Transfer{id=%d, from=%d, to=%d, amount=%.2f}",
                transactionId, senderId, receiverId, amount);
    }
}

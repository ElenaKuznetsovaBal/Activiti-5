package Multithreading;

public class WithdrawTransaction extends Transaction {
    private final int clientId;
    private final double amount;

    public WithdrawTransaction(int transactionId, int clientId, double amount) {
        super(transactionId, "WITHDRAW");
        this.clientId = clientId;
        this.amount = amount;
    }

    @Override
    public void process(Bank bank) throws Exception {
        Client client = bank.getClient(clientId);
        if (client != null) {
            client.lock();
            try {
                double oldBalance = client.getBalance();
                if (client.getBalance() >= amount) {
                    client.setBalance(oldBalance - amount);
                    bank.notifyObservers(String.format(
                            "Withdrawal successful: client %d -%.2f %s. Balance: %.2f -> %.2f",
                            clientId, amount, client.getCurrency(), oldBalance, client.getBalance()));
                } else {
                    throw new Exception(String.format(
                            "Insufficient funds: client %d has %.2f %s, tried to withdraw %.2f",
                            clientId, client.getBalance(), client.getCurrency(), amount));
                }
            } finally {
                client.unlock();
            }
        } else {
            throw new Exception("Client not found: " + clientId);
        }
    }

    @Override
    public String toString() {
        return String.format("Withdraw{id=%d, client=%d, amount=%.2f}",
                transactionId, clientId, amount);
    }
}

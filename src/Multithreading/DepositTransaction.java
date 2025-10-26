package Multithreading;

public class DepositTransaction extends Transaction {
    private final int clientId;
    private final double amount;

    public DepositTransaction(int transactionId, int clientId, double amount) {
        super(transactionId, "DEPOSIT");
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
                client.setBalance(oldBalance + amount);
                bank.notifyObservers(String.format(
                        "Deposit successful: client %d +%.2f %s. Balance: %.2f -> %.2f",
                        clientId, amount, client.getCurrency(), oldBalance, client.getBalance()));
            } finally {
                client.unlock();
            }
        } else {
            throw new Exception("Client not found: " + clientId);
        }
    }

    @Override
    public String toString() {
        return String.format("Deposit{id=%d, client=%d, amount=%.2f}",
                transactionId, clientId, amount);
    }
}

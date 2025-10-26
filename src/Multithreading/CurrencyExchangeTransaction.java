package Multithreading;

public class CurrencyExchangeTransaction extends Transaction {
    private final int clientId;
    private final String fromCurrency;
    private final String toCurrency;
    private final double amount;

    public CurrencyExchangeTransaction(int transactionId, int clientId,
                                       String fromCurrency, String toCurrency, double amount) {
        super(transactionId, "CURRENCY_EXCHANGE");
        this.clientId = clientId;
        this.fromCurrency = fromCurrency;
        this.toCurrency = toCurrency;
        this.amount = amount;
    }

    @Override
    public void process(Bank bank) throws Exception {
        bank.exchangeCurrency(clientId, fromCurrency, toCurrency, amount);
    }

    @Override
    public String toString() {
        return String.format("CurrencyExchange{id=%d, client=%d, %s->%s, amount=%.2f}",
                transactionId, clientId, fromCurrency, toCurrency, amount);
    }
}

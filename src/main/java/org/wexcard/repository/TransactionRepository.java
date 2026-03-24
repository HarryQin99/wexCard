package org.wexcard.repository;

import org.wexcard.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    @Query("SELECT COALESCE(SUM(t.amountInCents), 0) FROM Transaction t WHERE t.card.id = :cardId")
    long sumAmountByCardId(UUID cardId);
}

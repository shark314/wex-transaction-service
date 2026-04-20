package com.wex.transaction.repository;

import com.wex.transaction.domain.PurchaseTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<PurchaseTransaction, UUID> {
}
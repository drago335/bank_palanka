package org.example.repository;

import org.example.model.PaymentTransaction;
import org.example.model.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    List<PaymentTransaction> findAllBySenderIbanOrRecipientIbanOrderByTimestampDesc(
            String senderIban,
            String recipientIban
    );

    List<PaymentTransaction> findAllByStatusOrderByTimestampDesc(TransactionStatus status);

    List<PaymentTransaction> findAllByOrderByTimestampDesc();
}

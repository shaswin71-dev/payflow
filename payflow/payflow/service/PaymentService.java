
import java.util.Optional;
package com.payflow.service;

import com.payflow.entity.Payment;
import com.payflow.entity.PaymentStatus;
import com.payflow.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment processPayment(
            String sender,
            String receiver,
            BigDecimal amount,
            String idempotencyKey,
            boolean simulateFailure) {

       
        var existing = paymentRepository
                .findByIdempotencyKey(idempotencyKey);

        if (existing.isPresent()) {
            return existing.get();
        }

      
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be greater than zero");
        }

        if (sender == null || receiver == null ||
                sender.isBlank() || receiver.isBlank() ||
                sender.equals(receiver)) {
            throw new IllegalArgumentException(
                    "Invalid sender or receiver");
        }

      
        Payment payment = new Payment();
        payment.setSender(sender);
        payment.setReceiver(receiver);
        payment.setAmount(amount);
        payment.setIdempotencyKey(idempotencyKey);
        payment.setStatus(PaymentStatus.PROCESSING);

        paymentRepository.save(payment);

  
        int maxRetries = 3;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {

            payment.setRetryCount(attempt);

           
            boolean success = !simulateFailure || attempt == maxRetries;

            if (success) {
                payment.setStatus(PaymentStatus.SUCCESS);
                return paymentRepository.save(payment);
            }
        }

       
        payment.setStatus(PaymentStatus.FAILED);

        return paymentRepository.save(payment);
    }

    public Optional<Payment> getPayment(Long id) {
    return paymentRepository.findById(id);
   }
}

    


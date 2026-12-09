package com.it_tola.tola_store.util;

import com.it_tola.tola_store.Repository.OrderRepository;
import com.it_tola.tola_store.Repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class GenerateCodeNumber {

    @Autowired
    private OrderRepository  orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;
    public String getCodeNumber() {
        Long nextVal = orderRepository.getNextVal();
        return "TLK" + String.format("%06d",nextVal);
    }

    public String generateCodeGetWay(){
        Long nextVal = paymentRepository.getNextVal();
        return "TLK" + String.format("%06d",nextVal);
    }
}

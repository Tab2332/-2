package com.rental.vo;

import com.rental.entity.ReturnRecord;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderDetailVO extends OrderVO {

    private List<PaymentVO> payments;
    private ReturnRecord returnRecord;
    private ReviewVO review;
}

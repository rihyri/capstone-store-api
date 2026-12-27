package com.sparta.store_api.domain.point.service;

import com.sparta.store_api.domain.point.dto.request.PointChargeRequest;
import com.sparta.store_api.domain.point.dto.response.PointChargeResponse;
import com.sparta.store_api.domain.point.entity.PointCharge;
import com.sparta.store_api.domain.point.entity.PointLedger;
import com.sparta.store_api.domain.point.repository.PointChargeRepository;
import com.sparta.store_api.global.exception.BusinessException;
import com.sparta.store_api.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PointChargeService {

    private final PointChargeRepository chargeRepository;
    private final PointService pointService;

    // 회원 충전 신청 : 신청 행만 생긴다.
    @Transactional
    public PointChargeResponse request(Long userId, PointChargeRequest request) {
        PointCharge charge = chargeRepository.save(
            PointCharge.request(userId, request.amount(), request.depositorName())
        );
        return PointChargeResponse.from(charge);
    }

    // 관리자 승인 : 행 장금 → 상태 확인 → 포인트 지급 → 승인 기록
    @Transactional
    public PointChargeResponse approve(Long adminId, Long chargeId) {
        PointCharge charge= chargeRepository.findByIdForUpdate(chargeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND_POINT_CHARGE));

        charge.validateApprovable();
        PointLedger ledger = pointService.charge(charge.getUserId(), charge.getAmount());
        charge.approve(adminId, ledger.getId());

        return PointChargeResponse.from(charge);
    }
}

package com.ltl.runclub.module.fee.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.module.fee.dto.FeeItemCreateDTO;
import com.ltl.runclub.module.fee.dto.FeeStandardDTO;
import com.ltl.runclub.module.fee.entity.FeeItem;
import com.ltl.runclub.module.fee.entity.FeeStandard;
import com.ltl.runclub.module.fee.mapper.FeeItemMapper;
import com.ltl.runclub.module.fee.mapper.FeeStandardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 收费项目与收费标准
 */
@Service
@RequiredArgsConstructor
public class FeeItemService {

    private final FeeItemMapper feeItemMapper;
    private final FeeStandardMapper feeStandardMapper;

    /** 收费项目列表 */
    public List<FeeItem> list(Long clubId) {
        return feeItemMapper.selectList(Wrappers.<FeeItem>lambdaQuery()
                .eq(FeeItem::getClubId, clubId)
                .orderByAsc(FeeItem::getId));
    }

    /** 新增收费项目 */
    @Transactional
    public Long create(Long clubId, FeeItemCreateDTO dto) {
        FeeItem item = new FeeItem();
        item.setClubId(clubId);
        item.setItemName(dto.getItemName());
        item.setItemType(dto.getItemType() == null ? 3 : dto.getItemType());
        feeItemMapper.insert(item);
        return item.getId();
    }

    /**
     * 设置收费标准：先清空该项目旧标准，再批量写入新标准
     */
    @Transactional
    public void setStandards(Long itemId, List<FeeStandardDTO> standards) {
        FeeItem item = getOrThrow(itemId);
        feeStandardMapper.delete(Wrappers.<FeeStandard>lambdaQuery()
                .eq(FeeStandard::getItemId, itemId));
        if (standards == null || standards.isEmpty()) {
            return;
        }
        for (FeeStandardDTO dto : standards) {
            FeeStandard s = new FeeStandard();
            s.setItemId(itemId);
            s.setClubId(item.getClubId());
            s.setAmount(dto.getAmount());
            s.setPeriod(dto.getPeriod() == null ? 1 : dto.getPeriod());
            s.setApplyScope(dto.getApplyScope() == null ? 1 : dto.getApplyScope());
            s.setApplyRef(dto.getApplyRef());
            s.setEffectTime(dto.getEffectTime() == null ? LocalDateTime.now() : dto.getEffectTime());
            feeStandardMapper.insert(s);
        }
    }

    /** 获取收费项目，不存在抛错 */
    public FeeItem getOrThrow(Long itemId) {
        FeeItem item = feeItemMapper.selectById(itemId);
        if (item == null) {
            throw new BusinessException(ErrorCode.FEE_ITEM_NOT_FOUND);
        }
        return item;
    }

    /** 获取收费项目所属跑团，用于控制器鉴权 */
    public Long getClubId(Long itemId) {
        return getOrThrow(itemId).getClubId();
    }

    /**
     * 查询当前生效的全团收费标准（apply_scope=1）
     */
    public FeeStandard getActiveStandard(Long itemId) {
        return feeStandardMapper.selectOne(Wrappers.<FeeStandard>lambdaQuery()
                .eq(FeeStandard::getItemId, itemId)
                .eq(FeeStandard::getApplyScope, 1)
                .le(FeeStandard::getEffectTime, LocalDateTime.now())
                .orderByDesc(FeeStandard::getEffectTime)
                .last("LIMIT 1"));
    }
}

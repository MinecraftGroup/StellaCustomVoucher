package kr.hqservice.stella.voucher.core.listener

import kr.hqservice.framework.bukkit.core.listener.Listener
import kr.hqservice.framework.bukkit.core.listener.Subscribe
import kr.hqservice.stella.voucher.core.service.VoucherService
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot

/** 손에 든 교환권 우클릭 사용. */
@Listener
class VoucherUseListener(
    private val service: VoucherService,
) {
    @Subscribe
    fun onInteract(event: PlayerInteractEvent) {
        if (event.hand != EquipmentSlot.HAND) return
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return
        val item = event.player.inventory.itemInMainHand
        if (service.voucherKeyOf(item) == null) return
        event.isCancelled = true
        service.use(event.player, item)
    }
}

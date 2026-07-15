package kr.hqservice.stella.voucher.core.config

import kr.hqservice.framework.global.core.component.Service
import org.bukkit.Material
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.Plugin
import java.io.File

/**
 * 교환권 카탈로그. plugins/StellaCustomVoucher/config.yml — 없으면 기본값을 써준다.
 * 교환권 = 우클릭 소모 아이템: owned-permission 이 있으면 이미 보유 시 소모하지 않고 안내,
 * 아니면 commands(%player% 치환, 콘솔) 실행 후 1개 소모. 아이템 식별은 PDC(voucher_key).
 */
@Service
class VoucherConfig(
    private val plugin: Plugin,
) {
    data class VoucherEntry(
        val key: String,
        val displayName: String,
        val material: Material,
        val customModelData: Int,
        val lore: List<String>,
        val glint: Boolean,
        // 비어 있지 않으면: 사용자가 이 권한을 이미 가진 경우 소모하지 않는다 (치장 중복 방지)
        val ownedPermission: String,
        val commands: List<String>,
        val consumeMessage: String,
        val alreadyOwnedMessage: String,
    )

    var enabled: Boolean = true
        private set
    var vouchers: Map<String, VoucherEntry> = emptyMap()
        private set

    fun find(key: String): VoucherEntry? = vouchers[key.lowercase()]

    init {
        reload()
    }

    fun reload() {
        val file = File(plugin.dataFolder, "config.yml")
        if (!file.exists()) {
            writeDefault(file)
        }
        val yaml = YamlConfiguration.loadConfiguration(file)

        enabled = yaml.getBoolean("enabled", true)

        val map = linkedMapOf<String, VoucherEntry>()
        yaml.getMapList("vouchers").forEachIndexed { index, raw ->
            runCatching {
                val key = raw["key"]?.toString()?.trim()?.lowercase() ?: return@forEachIndexed
                val display = raw["display"] as? Map<*, *> ?: emptyMap<Any, Any>()
                val name = display["name"]?.toString() ?: key
                val material = Material.matchMaterial(display["material"]?.toString().orEmpty()) ?: Material.PAPER
                val customModelData = (display["custom-model-data"] as? Number)?.toInt() ?: 0
                val lore = (display["lore"] as? List<*>)?.map { it.toString() } ?: emptyList()
                val glint = raw["glint"] as? Boolean ?: true
                val ownedPermission = raw["owned-permission"]?.toString().orEmpty()
                val commands = (raw["commands"] as? List<*>)?.map { it.toString() } ?: emptyList()
                val consumeMessage = raw["consume-message"]?.toString()
                    ?: "<green>교환권을 사용했습니다."
                val alreadyOwnedMessage = raw["already-owned-message"]?.toString()
                    ?: "<yellow>이미 보유 중입니다. 교환권이 소모되지 않았습니다."
                map[key] = VoucherEntry(
                    key, name, material, customModelData, lore, glint,
                    ownedPermission, commands, consumeMessage, alreadyOwnedMessage,
                )
            }.onFailure {
                plugin.logger.warning("[StellaCustomVoucher] vouchers[$index] 파싱 실패: ${it.message}")
            }
        }
        vouchers = map
        plugin.logger.info("[StellaCustomVoucher] 교환권 ${map.size}종 로드: ${map.keys}")
    }

    private fun writeDefault(file: File) {
        file.parentFile?.mkdirs()
        file.writeText(DEFAULT_YAML, Charsets.UTF_8)
        plugin.logger.info("[StellaCustomVoucher] 기본 config.yml 생성: ${file.path}")
    }

    companion object {
        private val DEFAULT_YAML = """
            # =========================================================
            # StellaCustomVoucher — 교환권(우클릭 소모 아이템) 카탈로그
            # ---------------------------------------------------------
            # - 지급: /스텔라-교환권 지급 <플레이어> <키> <수량>  (OP/콘솔)
            # - 사용: 손에 들고 우클릭 → commands 실행(%player% 치환, 콘솔) 후 1개 소모
            # - owned-permission: 비어있지 않으면 이미 그 권한 보유 시 소모하지 않고 안내
            #   (치장 소유권 = stella.customcosmetic.own.<타입소문자>.<코스메틱키>)
            # - 아이템은 거래소/교환/우편에 태울 수 있음 (일반 아이템)
            # - config 에서 삭제된 키의 기존 아이템은 사용 시 "알 수 없는 교환권" 안내(미소모)
            # =========================================================
            enabled: true

            vouchers:
              - key: astronaut_chest
                glint: true
                owned-permission: "stella.customcosmetic.own.chest.astronaut_leather_chestplate"
                display:
                  name: "<aqua>우주비행사 흉갑 교환권"
                  material: PAPER
                  lore:
                    - "<gray>우클릭하면 소모되며"
                    - "<gray>치장 <aqua>우주비행사 흉갑</aqua> <gray>소유권을 얻습니다."
                commands:
                  - "lp user %player% permission set stella.customcosmetic.own.chest.astronaut_leather_chestplate true"
                consume-message: "<green>우주비행사 흉갑 치장을 획득했습니다! <gray>치장 메뉴에서 착용하세요."
                already-owned-message: "<yellow>이미 보유한 치장입니다. 교환권이 소모되지 않았습니다."
              - key: halloween_pumpkin_chest
                glint: true
                owned-permission: "stella.customcosmetic.own.chest.halloween_pumpkin_leather_chestplate"
                display:
                  name: "<gold>호박 흉갑 교환권"
                  material: PAPER
                  lore:
                    - "<gray>우클릭하면 소모되며"
                    - "<gray>치장 <gold>호박 흉갑</gold> <gray>소유권을 얻습니다."
                commands:
                  - "lp user %player% permission set stella.customcosmetic.own.chest.halloween_pumpkin_leather_chestplate true"
                consume-message: "<green>호박 흉갑 치장을 획득했습니다! <gray>치장 메뉴에서 착용하세요."
                already-owned-message: "<yellow>이미 보유한 치장입니다. 교환권이 소모되지 않았습니다."
              - key: bone_armor_chest
                glint: true
                owned-permission: "stella.customcosmetic.own.chest.bone_armor_leather_chestplate"
                display:
                  name: "<white>본 아머 흉갑 교환권"
                  material: PAPER
                  lore:
                    - "<gray>우클릭하면 소모되며"
                    - "<gray>치장 <white>본 아머 흉갑</white> <gray>소유권을 얻습니다."
                commands:
                  - "lp user %player% permission set stella.customcosmetic.own.chest.bone_armor_leather_chestplate true"
                consume-message: "<green>본 아머 흉갑 치장을 획득했습니다! <gray>치장 메뉴에서 착용하세요."
                already-owned-message: "<yellow>이미 보유한 치장입니다. 교환권이 소모되지 않았습니다."
        """.trimIndent() + "\n"
    }
}

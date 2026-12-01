package dev.kevin.kevamarre.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevamarre.domain.level.World
import dev.kevin.kevamarre.presentation.game.RuleCard
import dev.kevin.kevamarre.presentation.game.ToastKind
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.flag_0
import dev.kevin.kevamarre.resources.flag_1
import dev.kevin.kevamarre.resources.flag_2
import dev.kevin.kevamarre.resources.flag_3
import dev.kevin.kevamarre.resources.flag_4
import dev.kevin.kevamarre.resources.flag_5
import dev.kevin.kevamarre.resources.flag_6
import dev.kevin.kevamarre.resources.flag_7
import dev.kevin.kevamarre.resources.rope_0
import dev.kevin.kevamarre.resources.rope_1
import dev.kevin.kevamarre.resources.rope_2
import dev.kevin.kevamarre.resources.rope_3
import dev.kevin.kevamarre.resources.rope_4
import dev.kevin.kevamarre.resources.rope_5
import dev.kevin.kevamarre.resources.rope_6
import dev.kevin.kevamarre.resources.rule_capstan
import dev.kevin.kevamarre.resources.rule_chain
import dev.kevin.kevamarre.resources.rule_cross
import dev.kevin.kevamarre.resources.rule_rust
import dev.kevin.kevamarre.resources.rule_top
import dev.kevin.kevamarre.resources.toast_chained
import dev.kevin.kevamarre.resources.toast_hint_failed
import dev.kevin.kevamarre.resources.toast_locked
import dev.kevin.kevamarre.resources.toast_no_hint
import dev.kevin.kevamarre.resources.toast_occupied
import dev.kevin.kevamarre.resources.toast_pinned
import dev.kevin.kevamarre.resources.toast_select
import dev.kevin.kevamarre.resources.win_title_0
import dev.kevin.kevamarre.resources.win_title_1
import dev.kevin.kevamarre.resources.win_title_2
import dev.kevin.kevamarre.resources.win_title_3
import dev.kevin.kevamarre.resources.win_title_4
import dev.kevin.kevamarre.resources.win_title_5
import dev.kevin.kevamarre.resources.win_title_6
import dev.kevin.kevamarre.resources.win_title_7
import dev.kevin.kevamarre.resources.world_capstan
import dev.kevin.kevamarre.resources.world_chain
import dev.kevin.kevamarre.resources.world_port
import dev.kevin.kevamarre.resources.world_rust
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ROPES: List<StringResource>
    get() =
        listOf(
            Res.string.rope_0,
            Res.string.rope_1,
            Res.string.rope_2,
            Res.string.rope_3,
            Res.string.rope_4,
            Res.string.rope_5,
            Res.string.rope_6,
        )

private val WIN_TITLES: List<StringResource>
    get() =
        listOf(
            Res.string.win_title_0,
            Res.string.win_title_1,
            Res.string.win_title_2,
            Res.string.win_title_3,
            Res.string.win_title_4,
            Res.string.win_title_5,
            Res.string.win_title_6,
            Res.string.win_title_7,
        )

private val FLAGS: List<StringResource>
    get() =
        listOf(
            Res.string.flag_0,
            Res.string.flag_1,
            Res.string.flag_2,
            Res.string.flag_3,
            Res.string.flag_4,
            Res.string.flag_5,
            Res.string.flag_6,
            Res.string.flag_7,
        )

/** Nom d'un cordage pour le lecteur d'écran : sa couleur et sa forme. */
@Composable
fun ropeName(rope: Int): String = stringResource(ROPES[rope.mod(ROPES.size)])

/** Titre de victoire : il change d'une réussite à l'autre. */
@Composable
fun winTitle(index: Int): String = stringResource(WIN_TITLES[index.mod(WIN_TITLES.size)])

@Composable
fun flagName(index: Int): String = stringResource(FLAGS[index.mod(FLAGS.size)])

@Composable
fun worldName(world: World): String =
    stringResource(
        when (world) {
            World.PORT -> Res.string.world_port
            World.RUST -> Res.string.world_rust
            World.CAPSTAN -> Res.string.world_capstan
            World.CHAIN -> Res.string.world_chain
        },
    )

@Composable
fun ruleText(card: RuleCard): String =
    stringResource(
        when (card) {
            RuleCard.CROSS -> Res.string.rule_cross
            RuleCard.TOP_FIRST -> Res.string.rule_top
            RuleCard.RUST -> Res.string.rule_rust
            RuleCard.CAPSTAN -> Res.string.rule_capstan
            RuleCard.CHAIN -> Res.string.rule_chain
        },
    )

@Composable
fun toastText(kind: ToastKind): String =
    stringResource(
        when (kind) {
            ToastKind.PINNED -> Res.string.toast_pinned
            ToastKind.LOCKED -> Res.string.toast_locked
            ToastKind.CHAINED -> Res.string.toast_chained
            ToastKind.OCCUPIED -> Res.string.toast_occupied
            ToastKind.NO_HINT -> Res.string.toast_no_hint
            ToastKind.SELECT_FIRST -> Res.string.toast_select
            ToastKind.HINT_FAILED -> Res.string.toast_hint_failed
        },
    )

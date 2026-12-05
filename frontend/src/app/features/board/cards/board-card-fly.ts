import { Card as CardModel } from '../../../api';
import { CardTable, DECK_ZONE, HAND_ZONE, Pos } from 'ng-card-table';
import { BoardGeometry, FAN_SCALE, Pt } from '../geometry/board-geometry';
import { countBadgeSpot } from '../geometry/count-badge';

/** A hand card with its live table position — what a flight to the pile starts from. */
type PlayedCardSlot = Parameters<CardTable['flyToPile']>[0];

/** Discards leave one at a time, so a forfeited hand reads as a sequence rather than a blur. */
const FORFEIT_STAGGER_MS = 120;

/**
 * Bridges Keezen board geometry to the generic {@link CardTable} animations for the viewer's own
 * cards: a play, a forfeit, and a completed team trade become the card table's flyToPile /
 * tradeSwap calls. The other players' cards live on the table as face-down fans instead (see
 * opponent-fans.ts). This is game-specific glue the reusable ng-card-table library leaves to the host.
 */
export class BoardCardFly {
  /** Where each of the viewer's cards lay before the latest push changed the hand. */
  private handBefore = new Map<number, Pos>();

  /**
   * @param stacked whether the large board is on: a hand then lies as one stack under its
   *     card-count badge, which a traded card flies to, instead of as a fan.
   */
  constructor(
    private readonly geometry: () => BoardGeometry | undefined,
    private readonly cardTable: CardTable,
    private readonly stacked: () => boolean = () => false,
  ) {}

  /**
   * Note where each of the viewer's cards lies. Call it on every push, BEFORE the hand is updated:
   * a card the push takes away — the one given in a trade — can only be found where it was now.
   */
  noteHand(): void {
    this.handBefore = new Map(
      this.cardTable
        .cards()
        .filter((c) => c.zoneId === HAND_ZONE)
        .map((c) => [c.uuid, this.cardTable.positionOf(c.uuid)!]),
    );
  }

  /**
   * The viewer's own card as it currently sits in their hand. Snapshot it BEFORE the move is sent:
   * by the time the server confirms, the push has already taken the card out of the hand, so this
   * is the only moment its slot can be read (ported from the GWT captureCardStartPos).
   */
  handSlotOf(card: CardModel | undefined): PlayedCardSlot | undefined {
    return card ? this.cardTable.cards().find((c) => c.uuid === card.uuid) : undefined;
  }

  /** Fly the viewer's accepted card from its snapshotted hand slot to the pile, popping as it goes. */
  ownPlay(from: PlayedCardSlot | undefined, card: CardModel | undefined): void {
    if (from) this.cardTable.flyToPile(from, { pop: true });
    else if (card) this.cardTable.pile.update((pile) => [...pile, card]);
  }

  /** Forfeit: fly every card still in the viewer's hand to the pile, staggered like an opponent's. */
  ownForfeit(): void {
    this.cardTable
      .cards()
      .filter((c) => c.zoneId === HAND_ZONE) // the viewer's own — not the opponents' fans
      .forEach((c, i) => setTimeout(() => this.cardTable.flyToPile(c), i * FORFEIT_STAGGER_MS));
  }

  /**
   * Animate a completed card trade for a participant: the card you `gave` flies out to your
   * teammate's fan, and the King/Ace you `received` flies in from it to its slot in your hand.
   * Only the two teammates run this (their hands changed); opponents see nothing.
   */
  tradeSwap(otherId: string, received: CardModel, given: CardModel): void {
    const g = this.geometry();
    if (!g) return;
    const hand = this.partnerHand(g, otherId);
    const partner = { x: hand.x, y: hand.y, scale: FAN_SCALE };
    // The push already put the received card in the hand: it flies to where it lies there.
    const slot = this.cardTable.positionOf(received.uuid);
    if (!slot) return;
    // The given card has left the hand: it flies out from where it lay before.
    const from = this.handBefore.get(given.uuid) ?? slot;

    this.cardTable.tradeSwap(
      partner,
      { suit: given.suit, value: given.value, from },
      { uuid: received.uuid, suit: received.suit, value: received.value, to: slot },
    );
  }

  /**
   * Where the teammate's hand lies, in the card layer's %-space: the middle of their fan — or, on
   * the large board, the stack under their card-count badge.
   */
  private partnerHand(g: BoardGeometry, otherId: string): Pt {
    const badge = this.stacked() ? countBadgeSpot(g, otherId) : undefined;
    if (badge) return { x: badge.x / 6, y: badge.y / 6 };
    const seg = g.deckSegment(otherId);
    if (!seg) return this.cardTable.nextPositionIn(DECK_ZONE);
    return { x: (seg[0].x + seg[1].x) / 12, y: (seg[0].y + seg[1].y) / 12 };
  }
}

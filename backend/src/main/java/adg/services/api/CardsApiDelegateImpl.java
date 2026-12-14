package adg.services.api;

import adg.keezen.CardsDeckInterface;
import adg.keezen.GameSession;
import adg.processing.legal.ForfeitDispatch;
import adg.services.PublicCards;
import adg.services.bots.BotTurnDriver;
import adg.services.sse.SseEmitterService;
import com.adg.openapi.api.CardsApiDelegate;
import com.adg.openapi.model.Card;
import com.adg.openapi.model.CardResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class CardsApiDelegateImpl implements CardsApiDelegate {

  @org.springframework.beans.factory.annotation.Autowired
  private SseEmitterService sseEmitterService;

  @org.springframework.beans.factory.annotation.Autowired
  private BotTurnDriver botTurnDriver;

  @Override
  public ResponseEntity<List<Card>> getPlayerCards(String gameId, String playerId) {
    // Input validation
    if (gameId == null || playerId == null) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(List.of());
    }

    // Get the session
    GameSession session = Games.require(gameId);

    // Get the deck
    CardsDeckInterface cardsDeck = session.getCardsDeck();
    if (cardsDeck == null) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(List.of());
    }

    List<Card> playerCards = cardsDeck.getCardsForPlayer(playerId);

    return ResponseEntity.ok(playerCards);
  }

  @Override
  public ResponseEntity<Void> playerForfeits(String sessionId, String playerId) {
    GameSession session = Games.require(sessionId);
    return switch (ForfeitDispatch.forfeit(session, playerId)) {
      case NOT_ON_TURN -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
      case MUST_PLAY -> ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
      case FORFEITED -> {
        sseEmitterService.push(sessionId, session);
        botTurnDriver.ensureDriving(sessionId); // a bot may be next
        yield ResponseEntity.status(HttpStatus.OK).body(null);
      }
    };
  }

  @Override
  public ResponseEntity<CardResponse> getPubliclyAvailableCardInformation(String sessionId) {
    // 1️⃣ Validate input
    if (sessionId == null || sessionId.isBlank()) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    // 2️⃣ Get the game session
    GameSession session = Games.require(sessionId);

    // 3️⃣ Get the deck
    CardsDeckInterface cardsDeck = session.getCardsDeck();
    if (cardsDeck == null) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }

    // 4️⃣ Collect played cards as card IDs ("suit_value") for client-side resource lookup
    List<String> playedCardIds = PublicCards.playedIds(cardsDeck);

    // 5️⃣ Collect number of cards per player
    var nrOfCardsPerPlayer = cardsDeck.getNrOfCardsPerPlayer(); // Map<String, Integer>

    // 6️⃣ Construct response DTO
    CardResponse response =
        new CardResponse()
            .playedCards(playedCardIds)
            .nrOfCardsPerPlayer(nrOfCardsPerPlayer);

    // 7️⃣ Return 200 OK
    return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(response);
  }
}

package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import java.util.*;
import javax.annotation.Nonnull;
import uk.ac.bris.cs.scotlandyard.model.Board.GameState;
import uk.ac.bris.cs.scotlandyard.model.Move.*;
import uk.ac.bris.cs.scotlandyard.model.Piece.*;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.*;



/**
 * cw-model
 * Stage 1: Complete this class
 */
public final class MyGameStateFactory implements Factory<GameState> {

	@Nonnull
	@Override
	public GameState build(
			GameSetup setup,
			Player mrX,
			ImmutableList<Player> detectives) {

		if (setup == null || mrX == null || detectives == null) {
			throw new NullPointerException("At least one of setup, mrX, detectives is empty/undefined");
		}
		if (detectives.stream().anyMatch(detective -> detective == null)) {
			throw new NullPointerException("one or more detective element is null");
		}
		if (!mrX.isMrX()) {
			throw new IllegalArgumentException("Not a valid mrX");
		}
		if (detectives.stream().filter(player -> player.isMrX()).count() >= 1) {
			throw new IllegalArgumentException("More than one mrX");
		} // this passes two tests. It checks if mrX is swapped and if there is > mrX. (as already checked above if statements first)
		if (detectives.stream().map(Player::piece).distinct().count() != detectives.size()) {
			throw new IllegalArgumentException("Duplicate detectives are not allowed");
		}
		if (detectives.stream().map(Player::location).distinct().count() != detectives.size()) {
			throw new IllegalArgumentException("location overlap between detectives");
		}
		if (detectives.stream().filter(player -> (player.tickets().containsKey(Ticket.DOUBLE) && player.tickets().get(Ticket.DOUBLE) > 0)
				|| (player.tickets().containsKey(Ticket.SECRET) && player.tickets().get(Ticket.SECRET) > 0)).count() > 0) {
			throw new IllegalArgumentException("Detectives cannot have double and secret tickets");
		} // as the tickets method returns a immutable map so must use containsKey.
		if (setup.moves.isEmpty()) throw new IllegalArgumentException("Moves is empty!");
		if (setup.graph.nodes().isEmpty()) {
			throw new IllegalArgumentException("Graph is empty");
		}
		return new MyGameState(setup, ImmutableSet.of(Piece.MrX.MRX), ImmutableList.of(), mrX, detectives);
	}


	private final class MyGameState implements GameState {
		private GameSetup setup; // contains information about the game setup, such as the game board configuration and initial player positions.
		private ImmutableSet<Piece> remaining; // remaining set of players in the game.
		private ImmutableList<LogEntry> log; // travel log entries of mrX.
		private Player mrX;
		private ImmutableList<Player> detectives; // list of detectives.
		private ImmutableSet<Move> moves; // set of possible moves.
		private ImmutableSet<Piece> winner; // represents the set of winning players.

		private MyGameState( //constructor is private since only the build method in enclosing state will use it.
							 final GameSetup setup,
							 final ImmutableSet<Piece> remaining,
							 final ImmutableList<LogEntry> log,
							 final Player mrX,
							 final ImmutableList<Player> detectives) {

			this.setup = setup;
			this.remaining = remaining;
			this.log = log;
			this.mrX = mrX;
			this.detectives = detectives;
			this.winner = ImmutableSet.of();

			Set<SingleMove> detectiveAvailableMoves = new HashSet<>();
			for (Player detective : detectives) {
				if (remaining.contains(detective.piece())) {
					detectiveAvailableMoves.addAll(makeSingleMoves(setup, detectives, detective, detective.location()));
				}
			}

			Set<Move> mrXMoves = new HashSet<>();
			if (log.size() < setup.moves.size() - 1 && remaining.contains(mrX.piece())) {
				Set<DoubleMove> mrXDoubleMoves = makeDoubleMoves(setup, detectives, mrX, mrX.location());
				mrXMoves.addAll(mrXDoubleMoves);
			}

			if (log.size() < setup.moves.size() && remaining.contains(mrX.piece())) {
				Set<SingleMove> mrXSingleMoves = makeSingleMoves(setup, detectives, mrX, mrX.location());
				mrXMoves.addAll(mrXSingleMoves);
			}

			Set<Move> availableMoves = new HashSet<>();
			availableMoves.addAll(detectiveAvailableMoves);
			availableMoves.addAll(mrXMoves);


			Set<Piece> winningSet = new HashSet<>();
			if (mrXCaptured()){
				for (Player detective : detectives){
					winningSet.add(detective.piece());
				}
			} else if (detectiveTicketsEmpty() == 0){
				winningSet.add(mrX.piece());
			} else if (log.size() == setup.moves.size() && !mrXCaptured()){
				winningSet.add(mrX.piece());
			} else if (mrXSurrounded() && (mrXMoves.isEmpty())){
				for (Player detective : detectives){
					winningSet.add(detective.piece());
				}
			} else if (mrXMoves.isEmpty() && remaining.contains(mrX.piece())){
				for (Player detective : detectives){
					winningSet.add(detective.piece());
				}
			}

			winner = ImmutableSet.copyOf(winningSet);
			moves = ImmutableSet.copyOf(availableMoves);

		}
		private boolean mrXCaptured(){
			for (Player detective : detectives){
				if (mrX.location() == detective.location()){
					return true;
				}
			}
			return false;
		}

		private Integer detectiveTicketsEmpty(){
			int totalTickets = 0;
			for (Player detective : detectives) {
				for (int ticketCount : detective.tickets().values()){
					totalTickets += ticketCount;
				}
			}
			return totalTickets;
		}

		private boolean mrXSurrounded(){

			Set<Integer> detectiveLocations = new HashSet<>();
			for (Player detective : detectives) {
				detectiveLocations.add(detective.location());
			}

			for (int surrounding : setup.graph.adjacentNodes(mrX.location())) {
				if (!detectiveLocations.contains(surrounding)) {
					return false;
				}
			}
			return true;
		}

		@Nonnull
		@Override
		public GameSetup getSetup() {
			return setup;
		}

		@Nonnull
		@Override
		public ImmutableSet<Piece> getPlayers() {
			Set<Piece> playerPieces = new HashSet<>();
			playerPieces.add(mrX.piece());
			for (Player detective : detectives){
				playerPieces.add(detective.piece());
			}
			return ImmutableSet.copyOf(playerPieces);
		}

		@Nonnull
		@Override
		public Optional<Integer> getDetectiveLocation(Piece.Detective detective) {

			for (Player player : detectives) {
				if (player.piece() == detective) {
					return Optional.of(player.location());
				}
			}
			return Optional.empty();
		}
		@Nonnull
		@Override
		public Optional<TicketBoard> getPlayerTickets(Piece piece) {

			Player playerGetTickets = null;
			final Player playerToGetTickets; // This variable is final as when you reference a variable in an inner class, it must be declared final to ensure it is final during the lifecycle of the inner class.
			if (mrX.piece() == piece) {
				playerGetTickets = mrX;
			} else {
				for (Player detective : detectives) {
					if (detective.piece() == piece) {
						playerGetTickets = detective;
					}
				}
			}

			if (playerGetTickets == null) {
				return Optional.empty();
			}
			playerToGetTickets = playerGetTickets;
			TicketBoard ticketBoard = new TicketBoard() {

				@Override
				public int getCount(@Nonnull Ticket ticket) {
					return playerToGetTickets.tickets().getOrDefault(ticket, 0); //this method in Java accesses the corresponding value from a key in a Map interface.
				}
			};
			return Optional.of(ticketBoard);
		}

		@Nonnull
		@Override
		public ImmutableList<LogEntry> getMrXTravelLog() {
			return log;
		}

		@Nonnull
		@Override
		public ImmutableSet<Piece> getWinner() {
			return winner;

		}

		@Nonnull
		@Override
		public ImmutableSet<Move> getAvailableMoves() {
			if (winner.isEmpty()){
				return moves;
			}
			return ImmutableSet.of();
		}

		@Nonnull
		@Override
		public GameState advance(Move move) {
			if(!moves.contains(move)) throw new IllegalArgumentException("Illegal move: "+move);

			return move.accept(new Visitor<GameState>() {
				@Override
				public GameState visit(SingleMove singleMove) {
					List<LogEntry> logEntries = new ArrayList<>(log);
					LogEntry latestMove = null;
					if (move.commencedBy() == mrX.piece()) {
						if (setup.moves.get(logEntries.size())) {
							latestMove = LogEntry.reveal(singleMove.ticket, singleMove.destination);
						} else {
							latestMove = LogEntry.hidden(singleMove.ticket);
						}
						mrX = mrX.use(singleMove.ticket);
						mrX = mrX.at(singleMove.destination);
						logEntries.add(latestMove);
						remaining = updateRemainingPlayers(singleMove.commencedBy());
						return new MyGameState(setup, remaining, ImmutableList.copyOf(logEntries), mrX, detectives);

					} else {
						List<Player> newDetectives = new ArrayList<>();
						for (Player detective : detectives) {
							if (detective.piece() == singleMove.commencedBy()) {
								detective = detective.use(singleMove.ticket);
								detective = detective.at(singleMove.destination);
								newDetectives.add(detective);
								mrX = mrX.give(singleMove.ticket);
							} else {
								newDetectives.add(detective);
							}
						}
						remaining = updateRemainingPlayers(singleMove.commencedBy());
						return new MyGameState(setup, remaining, ImmutableList.copyOf(logEntries), mrX, ImmutableList.copyOf(newDetectives));
					}
				}

				@Override
				public GameState visit(DoubleMove doubleMove) {
					List<LogEntry> logEntries = new ArrayList<>(log);
					LogEntry firstMove = null;
					LogEntry secondMove = null;
					if (doubleMove.commencedBy() == mrX.piece()) {
						if (setup.moves.get(logEntries.size())) {
							firstMove = LogEntry.reveal(doubleMove.ticket1, doubleMove.destination1);
						} else {
							firstMove = LogEntry.hidden(doubleMove.ticket1);
						}
						mrX = mrX.use(doubleMove.ticket1);
						mrX = mrX.at(doubleMove.destination1);
						logEntries.add(firstMove);
						if (setup.moves.get(logEntries.size())) {
							secondMove = LogEntry.reveal(doubleMove.ticket2, doubleMove.destination2);
						} else {
							secondMove = LogEntry.hidden(doubleMove.ticket2);
						}
						mrX = mrX.use(doubleMove.ticket2);
						mrX = mrX.at(doubleMove.destination2);
						logEntries.add(secondMove);
						remaining = updateRemainingPlayers(doubleMove.commencedBy());
						mrX = mrX.use(Ticket.DOUBLE);

					}

					return new MyGameState(setup, remaining, ImmutableList.copyOf(logEntries), mrX, detectives);
				}
			});
		}

		private ImmutableSet<Piece> updateRemainingPlayers(Piece movePiece) {

			Set<Piece> updatedRemaining = new HashSet<>(remaining);

			if (movePiece.isMrX()){
				updatedRemaining.clear();
				for (Player detective : detectives){
					updatedRemaining.add(detective.piece());
				}
			} else if (movePiece.isDetective()){
				//for (Player detective : detectives) {
					//if (detective.piece() == movePiece) {
						updatedRemaining.remove(movePiece);
					//}
				//}

				if (updatedRemaining.isEmpty()){ updatedRemaining.add(mrX.piece());}

				Set<SingleMove> detectiveAvailableMoves = new HashSet<>();
				for (Player detective : detectives) {
					if (updatedRemaining.contains(detective.piece())) {
						detectiveAvailableMoves.addAll(makeSingleMoves(setup, detectives, detective, detective.location()));
					}
				}
				if (detectiveAvailableMoves.isEmpty()){
					updatedRemaining.clear();
					updatedRemaining.add(mrX.piece());
				}
			}
			return ImmutableSet.copyOf(updatedRemaining);
		}

		private static Set<SingleMove> makeSingleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			Set<SingleMove> singleMoves = new HashSet<>();

			Set<Integer> detectiveLocations = new HashSet<>();
			for (Player detective : detectives) {
				detectiveLocations.add(detective.location());
			}
			for (int destination : setup.graph.adjacentNodes(source)) {
				if (!detectiveLocations.contains(destination)) {
					for (Transport t : setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of())) {
						if (player.has(t.requiredTicket())) {
							singleMoves.add(new SingleMove(player.piece(), source, t.requiredTicket(), destination));
						}
					}
					if (player.hasAtLeast(Ticket.SECRET, 1) && player.isMrX()) {
						singleMoves.add(new SingleMove(player.piece(), source, Ticket.SECRET, destination));
					}
				}
			}
			return singleMoves;
		}
		private static Set<DoubleMove> makeDoubleMoves(GameSetup setup, List<Player> detectives, Player player, int source) {
			Set<DoubleMove> doubleMoves = new HashSet<>();

			Set<Integer> detectiveLocations = new HashSet<>();
			for (Player detective : detectives) {
				detectiveLocations.add(detective.location());
			}

			if (player.has(Ticket.DOUBLE) && player.isMrX()) {
				for (int destination : setup.graph.adjacentNodes(source)) {
					if (!detectiveLocations.contains(destination)) {
						for (Transport t : setup.graph.edgeValueOrDefault(source, destination, ImmutableSet.of())) {
							if (player.has(t.requiredTicket())) {
								Ticket ticket1 = t.requiredTicket();
								for (int destination2 : setup.graph.adjacentNodes(destination)) {
									if (!detectiveLocations.contains(destination2)) {
										for (Transport t2 : setup.graph.edgeValueOrDefault(destination, destination2, ImmutableSet.of())) {
											if (player.has(t2.requiredTicket())) {
												Ticket ticket2 = t2.requiredTicket();
												if (ticket1 == ticket2) {
													if (player.hasAtLeast(ticket1, 2)) {
														doubleMoves.add(new DoubleMove(player.piece(), source, ticket1, destination, ticket2, destination2));
													}
												} else {
													doubleMoves.add(new DoubleMove(player.piece(), source, ticket1, destination, ticket2, destination2));
												}
												if (player.hasAtLeast(Ticket.SECRET, 1)){
													doubleMoves.add(new DoubleMove(player.piece(), source, Ticket.SECRET, destination, ticket2, destination2));
													doubleMoves.add(new DoubleMove(player.piece(), source, ticket1, destination, Ticket.SECRET, destination2));
												}
												if (player.hasAtLeast(Ticket.SECRET, 2)) {
													doubleMoves.add(new DoubleMove(player.piece(), source, Ticket.SECRET, destination, Ticket.SECRET, destination2));
												}
											}
										}
									}
								}
							}
						}
					}
				}
			}
			return doubleMoves;
		}
	}
		}

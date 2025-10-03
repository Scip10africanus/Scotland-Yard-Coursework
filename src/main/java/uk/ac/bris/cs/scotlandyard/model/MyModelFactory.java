package uk.ac.bris.cs.scotlandyard.model;

import com.google.common.collect.ImmutableList;

import javax.annotation.Nonnull;

import com.google.common.collect.ImmutableSet;
import uk.ac.bris.cs.scotlandyard.model.ScotlandYard.Factory;

import java.util.ArrayList;

import uk.ac.bris.cs.scotlandyard.model.Model.Observer;

import java.util.List;



/**
 * cw-model
 * Stage 2: Complete this class
 */
public final class MyModelFactory implements Factory<Model> {

	@Nonnull @Override public Model build(GameSetup setup,
	                                      Player mrX,
	                                      ImmutableList<Player> detectives) {

		return new Model() {
			private Board.GameState gameState = new MyGameStateFactory().build(setup, mrX, detectives);
			private final List<Observer> observers = new ArrayList<>();
			@Nonnull
			@Override
			public Board getCurrentBoard() {
				return gameState;
			}

			@Override
			public void registerObserver(@Nonnull Observer observer) {
				if (observer == null) {
					throw new NullPointerException("Observer cannot be null");
				} else if (observers.contains(observer)){
					throw new IllegalArgumentException("Observer is already registered");
				}
				observers.add(observer);
			}

			@Override
			public void unregisterObserver(@Nonnull Observer observer) {
				if (observer == null) {
					throw new NullPointerException("Observer cannot be null");
				} else if (!observers.contains(observer)){
					throw new IllegalArgumentException("Observer not registered");
				}
				observers.remove(observer);
			}

			@Nonnull
			@Override
			public ImmutableSet<Observer> getObservers() {
				return ImmutableSet.copyOf(observers);
			}

			@Override
			public void chooseMove(@Nonnull Move move) {

				gameState = gameState.advance(move);

				for (Observer observer : observers){
						if (!gameState.getWinner().isEmpty()){
							observer.onModelChanged(gameState, Observer.Event.GAME_OVER);
					   } else {
							observer.onModelChanged(gameState, Observer.Event.MOVE_MADE);
					   }
				}


			}
		};





	}
}

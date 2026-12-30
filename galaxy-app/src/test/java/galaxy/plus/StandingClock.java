package galaxy.plus;

import com.jme3.system.Timer;

/**
 * A clock that always shows the same time, so that two clicks are a quick double-click even if the computer is busy.
 * Each frame still seems to take a while.
 */
final class StandingClock extends Timer {
	private static final float FRAMES_PER_SECOND = 60f;

	@Override
	public long getTime() {
		return 0;
	}

	@Override
	public long getResolution() {
		return 1;
	}

	@Override
	public float getFrameRate() {
		return FRAMES_PER_SECOND;
	}

	@Override
	public float getTimePerFrame() {
		return 1f / FRAMES_PER_SECOND;
	}

	@Override
	public void update() {
		// the time stands still
	}

	@Override
	public void reset() {
		// the time stands still
	}
}

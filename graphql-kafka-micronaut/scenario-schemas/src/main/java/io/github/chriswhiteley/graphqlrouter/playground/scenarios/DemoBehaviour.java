package io.github.chriswhiteley.graphqlrouter.playground.scenarios;

/** Demonstration-only failure/delay controls, separate from business services. */
public final class DemoBehaviour {
    private final String region;
    public DemoBehaviour(String region) { this.region = region; }
    public void simulate(String failIn, String delayIn, Integer delayMillis) throws InterruptedException {
        if (delayMillis == null) delayMillis = 0;
        if (delayMillis < 0 || delayMillis > 10_000) throw new IllegalArgumentException("delayMillis must be between 0 and 10000");
        if (region.equals(failIn)) throw new IllegalStateException("Demonstration resolver failure in " + region);
        if (delayMillis > 0 && (delayIn == null || region.equals(delayIn))) Thread.sleep(delayMillis);
    }
}

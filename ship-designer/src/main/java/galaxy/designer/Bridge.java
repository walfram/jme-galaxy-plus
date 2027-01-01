package galaxy.designer;

import com.jme3.math.Vector3f;
import shared.jme.mesh.Face;

import java.util.List;

/**
 * The bridge on the deck, at the rear of the hull: a tower with leaning walls, and a band of windows under its roof.
 */
record Bridge() {
	private static final float DECK = HullSection.HALF_HEIGHT;

	List<Face> tower() {
		// starts inside the hull, which gets lower towards the stern
		return new Skin(List.of(storey(0.6f * DECK, -0.15f, -0.65f, 0.1f), sill())).sides();
	}

	List<Face> windows() {
		return new Skin(List.of(sill(), lintel())).sides();
	}

	List<Face> roof() {
		Skin roof = new Skin(List.of(lintel(), storey(DECK + 0.097f, -0.325f, -0.55f, 0.048f)));
		return List.of(roof.sides(), roof.end()).stream().flatMap(List::stream).toList();
	}

	private List<Vector3f> sill() {
		return storey(DECK + 0.055f, -0.255f, -0.585f, 0.071f);
	}

	private List<Vector3f> lintel() {
		return storey(DECK + 0.083f, -0.285f, -0.57f, 0.062f);
	}

	/**
	 * Eight corners, narrower at the front than at the back.
	 */
	private List<Vector3f> storey(float y, float front, float back, float halfWidth) {
		float length = front - back;
		float shoulder = front - 0.26f * length;
		float hip = back + 0.16f * length;
		float nose = 0.42f * halfWidth;
		float rear = 0.6f * halfWidth;
		return List.of(
				new Vector3f(nose, y, front), new Vector3f(halfWidth, y, shoulder),
				new Vector3f(halfWidth, y, hip), new Vector3f(rear, y, back),
				new Vector3f(-rear, y, back), new Vector3f(-halfWidth, y, hip),
				new Vector3f(-halfWidth, y, shoulder), new Vector3f(-nose, y, front));
	}
}

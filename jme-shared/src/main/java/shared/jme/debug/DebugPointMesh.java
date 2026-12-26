package shared.jme.debug;

import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import com.jme3.util.BufferUtils;

import java.nio.FloatBuffer;
import java.util.List;

public final class DebugPointMesh extends Mesh {
	public DebugPointMesh(List<Vector3f> points) {
		this(BufferUtils.createFloatBuffer(points.toArray(Vector3f[]::new)));
	}

	public DebugPointMesh(float[] pointData) {
		this(BufferUtils.createFloatBuffer(pointData));
	}

	public DebugPointMesh(Vector3f[] vertices) {
		this(BufferUtils.createFloatBuffer(vertices));
	}

	public DebugPointMesh(FloatBuffer positionBuffer) {
		setMode(Mode.Points);

		setBuffer(VertexBuffer.Type.Position, 3, positionBuffer);

		updateBound();
		updateCounts();
	}
}

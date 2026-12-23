package shared.jme.mesh;

import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer.Type;
import com.jme3.scene.mesh.IndexBuffer;
import com.jme3.util.BufferUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * The faces of an existing mesh, read from its buffers.
 */
final class MeshFaces {
	private final Mesh source;

	MeshFaces(Mesh source) {
		this.source = source;
	}

	List<Face> triangles() {
		IndexBuffer indexBuffer = source.getIndicesAsList();
		Vector3f[] vertices = BufferUtils.getVector3Array(source.getFloatBuffer(Type.Position));

		int triangleCount = indexBuffer.size() / 3;
		List<Face> triangles = new ArrayList<>(triangleCount);

		for (int idx = 0; idx < triangleCount; idx++) {
			triangles.add(
					new TriangleFace(
							vertices[indexBuffer.get(idx * 3)],
							vertices[indexBuffer.get(idx * 3 + 1)],
							vertices[indexBuffer.get(idx * 3 + 2)]
					)
			);
		}

		return triangles;
	}
}

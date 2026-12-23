package shared.jme.mesh;

import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer.Type;
import com.jme3.util.BufferUtils;

import java.util.List;
import java.util.stream.IntStream;

public class FlatShadedMesh extends Mesh {

	public FlatShadedMesh(Mesh source) {
		this(new MeshFaces(source).triangles());
	}

	public FlatShadedMesh(List<Face> faces) {
		setMode(Mode.Triangles);

		setBuffer(Type.Position, 3,
				BufferUtils.createFloatBuffer(
						faces.stream().flatMap(f -> f.points().stream()).toArray(Vector3f[]::new)
				)
		);

		setBuffer(Type.Normal, 3,
				BufferUtils.createFloatBuffer(
						faces.stream().flatMap(f -> f.normals().stream()).toArray(Vector3f[]::new)
				)
		);

		int triangleCount = faces.stream().mapToInt(Face::triangleCount).sum();
		setBuffer(Type.Index, 3, BufferUtils.createIntBuffer(IntStream.range(0, triangleCount * 3).toArray()));

		setBuffer(Type.TexCoord, 2,
				BufferUtils.createFloatBuffer(
						faces.stream().flatMap(f -> f.texCoords().stream()).toArray(Vector2f[]::new)
				)
		);

		updateBound();
		updateCounts();
	}

//  @Deprecated
//  public FlatShadedMesh(List<Triangle> triangles) {
//    setMode(Mode.Triangles);
//    setBuffer(Type.Position, 3,
//        floatBuffer(
//            triangles.stream().flatMap(t -> Stream.of(t.get1(), t.get2(), t.get3())).toArray(Vector3f[]::new)
//        )
//    );
//    setBuffer(Type.Normal, 3,
//        floatBuffer(
//            triangles.stream().flatMap(t -> Stream.of(t.getNormal(), t.getNormal(), t.getNormal())).toArray(Vector3f[]::new)
//        )
//    );
//    setBuffer(Type.Index, 3,
//        intBuffer(
//            IntStream.range(0, triangles.size() * 3).toArray()
//        )
//    );
//    updateBound();
//    updateCounts();
//  }

}

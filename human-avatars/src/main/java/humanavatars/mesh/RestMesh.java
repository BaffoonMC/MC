package humanavatars.mesh;

/** A body part at rest, ready to be bent and drawn: four corners per quad, each with place, normal, texture and joints. */
public final class RestMesh {
	public final float[] pos, nrm, uv;
	public final byte[] jointIndex, jointWeight, alt;
	public final Joint[] joints;
	public final int altBone;
	public final int vertexCount;

	RestMesh(float[] pos, float[] nrm, float[] uv, byte[] jointIndex, byte[] jointWeight, byte[] alt, Joint[] joints, int altBone) {
		this.pos = pos; this.nrm = nrm; this.uv = uv;
		this.jointIndex = jointIndex; this.jointWeight = jointWeight; this.alt = alt;
		this.joints = joints; this.altBone = altBone;
		this.vertexCount = pos.length / 3;
	}

	public static final RestMesh EMPTY = new RestMesh(new float[0], new float[0], new float[0], new byte[0], new byte[0], new byte[0], new Joint[0], -1);
}

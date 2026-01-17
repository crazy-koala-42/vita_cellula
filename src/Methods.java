import org.lwjgl.opengl.GL11;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import java.io.InputStream;
import org.lwjgl.BufferUtils;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.io.FileWriter;
import java.io.IOException;

public class Methods{
	public static boolean chance(double c) {return (Math.random()<c);}
	public static int getCount(Cell[][] list, Cell type) {
		int n =0;
		for(int i = 0; i < list.length; i++) {
			for(int j = 0; j < list[i].length; j++) {
				if(list[i][j] == type) n++;
			}
		}
		return n;
	}
	public static int weight(double[] weights) {
		int total = weights.length;
		double n  =0.0;
		double m = 1.0;
		int t = 0;
		for(int i = 0; i < total; i++) {
			if(chance(weights[i]/m)) {
				t = i;
			} else {
				n += weights[i];
				m -= n;
			}
		}
		return t;
	}
	public static boolean inGrid(int x, int y) {
		int gh = Core.GRID_H;
		int gw = Core.GRID_W;
		return (x >= 0 && x < gw && y >=0 && y<gh);
	}
	public static int[][] circle(int x, int y, int r){
		int r2 = r*r;int count=0;
		for(int i=-r; i <= r;i++) {
			for(int j=-r;j<=r;j++) {
				if(inGrid(x+i,y+i) && i*i + j*j <= r2) count++;
			}
		}
		int[][] cells = new int[count][2];
		count=0;
		for(int i=-r; i <= r;i++) {
			for(int j=-r;j<=r;j++) {
				if(inGrid(x+i,y+i) && i*i + j*j <= r2) {
					cells[count][0] = x+i;cells[count][1]=y+j;count++;
				}
			}
		}
		return cells;
	}
	public static int loadTexture(String path) {
		int texID;
		 try (MemoryStack stack = MemoryStack.stackPush()) {
		        IntBuffer w = stack.mallocInt(1);
		        IntBuffer h = stack.mallocInt(1);
		        IntBuffer comp = stack.mallocInt(1);
		        InputStream is =  Core.class.getResourceAsStream(path);
		        byte[] bytes = {};
		        try {
					bytes = is.readAllBytes();
				} catch (IOException e) {
					
					e.printStackTrace();
				}
		        ByteBuffer buffer = BufferUtils.createByteBuffer(bytes.length);
		        buffer.put(bytes).flip();
		        STBImage.stbi_set_flip_vertically_on_load(false);
		        ByteBuffer image = STBImage.stbi_load_from_memory(buffer,w,h,comp,4);

		        if (image == null) {
		            throw new RuntimeException("Failed to load texture: " + path);
		        }

		        texID = GL11.glGenTextures();
		        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texID);

		        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
		        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);

		        GL11.glTexImage2D(
		            GL11.GL_TEXTURE_2D,
		            0,
		            GL11.GL_RGBA,
		            w.get(0),
		            h.get(0),
		            0,
		            GL11.GL_RGBA,
		            GL11.GL_UNSIGNED_BYTE,
		            image
		        );

		        STBImage.stbi_image_free(image);
		    }
		return texID;
	}
	public static void writeToFile(String path, String data) {
		try(FileWriter w = new FileWriter(path)){w.write(data);}catch (IOException e) {e.printStackTrace();}
	}

	
}
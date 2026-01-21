import java.util.Arrays;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import java.nio.IntBuffer;
import org.lwjgl.system.MemoryStack;
import java.util.ArrayList;
public class Core {
	static double acc = 0.0;
	static long lastTime = System.nanoTime();
	static double TPS =20.0;
	static final double NS_PER_TICK = 1000000000.0 / TPS;
	enum GameStates {
		SELECTION, PLAYING, GAME_OVER
	}
    static Cell wall = new Cell(false, false,'#');
    static Cell empty = new Cell(true, false, ' ');
    static Cell user = new Cell(true, true,'o');
    static Cell enemy = new Cell(true, true,'x');
    static Cell bomb = new Cell(false, false, '*');
    static Cell spore = new Cell(false, false, '+');
    static int cursor_tex;
    static Cell[] cell_types = {empty,wall,user,enemy,spore,bomb};
    static int bombs_left = 1;
    static int spores_left = 1;
    static int cell_left = 8;
    static final int GRID_H = 20;
    static final int GRID_W = GRID_H;
    static  int WINDOW_H = 900;
    static  int WINDOW_W = 1600;
    static Cell[][] grid = new Cell[GRID_H][GRID_W];
    static long startNano = 0;
    static int EXPLOSION_RADIUS = 5;
    static int SPORE_RADIUS = 4;
    static int MAX_SPORES = 5;
    
    static long window;
    
    static double[] userWeights  = {0.5, 0.4, 0.1};
    static double[] enemyWeights = {0.4, 0.5, 0.1};
    static final int SCALE = 2;
    static final int TILE_SIZE = 16*SCALE;
    static final int TILE_COUNT = 8;
    static final int TEX_W = 16 * TILE_COUNT;
    static final int TEX_H = 16;
    static int font;
    static int tileset;
    static GameStates state = GameStates.SELECTION;
    static int cursor_x = 0;
    static int cursor_y  =0;
    static int selectedCell = 0;
    public static void main(String[] args) {
    	
        if (!GLFW.glfwInit()) {
        	
            throw new IllegalStateException("Failed to init GLFW");
            
        }
        GLFW.glfwWindowHint(GLFW.GLFW_RESIZABLE, 0);
window  = GLFW.glfwCreateWindow(WINDOW_W, WINDOW_H, "Vita Cellula", 0,0);
        
        GLFW.glfwMakeContextCurrent(window);
        GLFW.glfwSwapInterval(4);
        GLFW.glfwShowWindow(window);
        GL.createCapabilities();
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0, WINDOW_W,WINDOW_H, 0,-1, 1);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glLoadIdentity();
        font = Methods.loadTexture("/assets/textures/font.png");
        tileset = Methods.loadTexture("/assets/textures/tilemap.png");

        for(int i = 0;i<GRID_H;i++) {
        	for(int j=0;j<GRID_W;j++) {
        		grid[i][j] = (Methods.chance(0.1))?wall:empty;
        	}
        }
      /*grid[4][5] = enemy;
      grid[7][0] = enemy;
      grid[6][9] = enemy;
      grid[6][13] = enemy;
      grid[8][16] = enemy;
      grid[5][17] = enemy;
      grid[4][14] = enemy;
      grid[5][8] = enemy;*/
      
        while (!GLFW.glfwWindowShouldClose(window)) {
        	GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glClearColor(0f, 0f, 0f, 1.0f);
        	userWeights = new double[] {0.5,0.4,0.1};
    		enemyWeights = new double[] {0.4,0.5,0.1};
        	long now = System.nanoTime();
        	acc += (now-lastTime)/NS_PER_TICK;
        	lastTime = now;
        	cursor_tex = Methods.loadTexture("/assets/textures/cursor.png");
        	
        	while(acc>=1) {
        		switch(state) {
        		case PLAYING: renderGrid();tick();break;
        		case SELECTION: renderGrid();cellSelection();break;
        		case GAME_OVER: gameOver();break;
        		default:break;
        		}
        		acc--;
        	}
        	
    		
    		
    		try(MemoryStack stack = MemoryStack.stackPush()){
    			IntBuffer w = stack.mallocInt(1);
    			IntBuffer h = stack.mallocInt(1);
    			GLFW.glfwGetWindowSize(window, w, h);
    			WINDOW_H = h.get(0);
    			WINDOW_W = w.get(0);
    		}
    		
            GLFW.glfwSwapBuffers(window);
            GLFW.glfwPollEvents();
           
        }

        //System.out.println(grid[0].length);
        GLFW.glfwTerminate();
        drawGridAscii();
        //System.out.println(window);
    }
    
    public static void drawGridAscii() {
    	for(int i = 0; i<GRID_H;i++) {
    		for(int j = 0;j<GRID_W;j++) {
    			System.out.print(grid[i][j].id);
    		}
    		System.out.print('\n');
    	}
    }
    
	public static void spread(Cell c, int x, int y, Cell[][] newGrid) {
	        if (!c.isActive) return;

	        double[] weights = (c == user) ? userWeights : enemyWeights;
	        Cell opp = (c == user) ? enemy : user;
	        int spreadType = Methods.weight(weights);
	        if (spreadType == 2) return;
	        int[][] ortho = {{1,0},{-1,0},{0,1},{0,-1}};
	        int[][] diag  = {{1,1},{-1,1},{1,-1},{-1,-1}};
	        int[][] dirs = (spreadType == 1) ? diag : ortho;
	        int attempts = 0;
	        boolean[] used = new boolean[4];
	        while (attempts < 4) {
	
	            int d;
	            do {
	                d = (int)(Math.random() * 4);
	            } while (used[d]);
	            used[d] = true;
	
	            int dx = x + dirs[d][0];
	            int dy = y + dirs[d][1];
	
	            if (dx < 0 || dx >= GRID_W || dy < 0 || dy >= GRID_H) {
	                attempts++;
	                continue;
	            }
	
	            Cell target = grid[dx][dy];
	
	            if (target == bomb) {
	                explode(dx, dy, newGrid);
	                return;
	            }
	
	            if (target == spore) {
	                releaseSpores(c, dx, dy, newGrid);
	                return;
	            }
	
	            if (!target.isReplaceable) {
	                attempts++;
	                continue;
	            }
	
	            if (target == empty) {
	                newGrid[dx][dy] = c;
	                return;
	            }
	
	            if (target == opp) {
	                if (Math.random() < 0.4) {
	                    newGrid[dx][dy] = c;
	                    weights[0]-=0.025;
	                    weights[1]-=0.025;
	                    weights[2]+=0.05;
	                    if(c==user) userWeights=weights;
	                    else enemyWeights=weights;
	                    return;
	                }
	                attempts++;
	                continue;
	            }
	
	            return;
	        }
	}
	
	public static void explode(int x, int y,Cell[][] newGrid) {
		//if (grid[x][y] != bomb) return;
		grid[x][y] = empty;System.out.println("Bomb detonated.");
		int[][] cells_to_explode = Methods.circle(x, y, EXPLOSION_RADIUS);
		for(int n = 0; n<cells_to_explode.length; n++) {
			int dx = cells_to_explode[n][0];
			int dy = cells_to_explode[n][1];
			if(!Methods.inGrid(dx, dy)) continue;
			int i = Arrays.asList(cell_types).indexOf(grid[dx][dy]);//empty,wall,user,enemy,spore,bomb
			switch(i) {
			case 1: 
				break;
			case 5:
				
				    explode(dx,dy,newGrid);
				
			default:
				newGrid[dx][dy] = empty;
				
				break;
			}
		}
	}
	
	public static void releaseSpores(Cell c, int x, int y,Cell[][] newGrid) {
		// if (grid[x][y] != spore) return;
		grid[x][y] = empty;newGrid[x][y]=empty;System.out.println("Spores released");
		int[][] cells_to_spread = Methods.circle(x, y, SPORE_RADIUS);
		int cells_remaining = MAX_SPORES;
		double probability = 1.0/cells_to_spread.length;
		for(int n = 0; n < cells_to_spread.length && cells_remaining > 0; n++) {
			int dx = cells_to_spread[n][0];
			int dy = cells_to_spread[n][1];
			if(!Methods.inGrid(dx, dy)) continue;
				int i = Arrays.asList(cell_types).indexOf(grid[dx][dy]);
				if(Methods.inGrid(dx, dy)) {
				switch(i) {
				case 1: break;
				case 5: explode(dx,dy,newGrid);break;
				case 4: releaseSpores(c,dx,dy,newGrid);break;
				default:
					if(Methods.chance(probability)){newGrid[dx][dy] = c;cells_remaining--;}break;
				}
			}
			
		}
	}
	
	
	public static void tick() {
		
        Cell[][] new_grid = new Cell[GRID_H][GRID_W];
        for (int i = 0; i < GRID_H; i++) {
            for (int j = 0; j < GRID_W; j++) {
                new_grid[i][j] = grid[i][j];
            }
        }
        for (int i = 0; i < GRID_H; i++) {
            for (int j = 0; j < GRID_W; j++) {
                spread(grid[i][j], i, j, new_grid);
            }
        }
        grid = new_grid;
        long t = (long)15e9;
        int time = (int)(Math.floor((System.nanoTime()-startNano)/10e8));
        int s = time;
        
        if(System.nanoTime() > startNano+t) state = GameStates.GAME_OVER;
        writeText("\u0000YOU: "+Methods.getCount(grid, user), 200, 10, 2.0f);
        writeText("\u0001COMPUTER: "+Methods.getCount(grid, enemy),200,50,2.0f);
        writeText("TIME: "+s+"s",700,80,2.0f);
	}
	
	public static void drawTile(int idx,int x, int y) {
		float u0 = (idx * 16f) / TEX_W;
		float u1 = ((idx+1) * 16f) / TEX_W;
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, tileset);
		GL11.glBegin(GL11.GL_QUADS);
			GL11.glTexCoord2d(u0, 0);//top_left
			GL11.glVertex2f(x, y);
			GL11.glTexCoord2d(u1, 0);//top_right
			GL11.glVertex2f(x+TILE_SIZE,y);
			GL11.glTexCoord2d(u1,1);//bottom_right
			GL11.glVertex2f(x+TILE_SIZE, y+TILE_SIZE);
			GL11.glTexCoord2d(u0, 1);//bottom_left
			GL11.glVertex2f(x, y+TILE_SIZE);
		GL11.glEnd();
	}
	//wh/2 - tile size * [grid h/2]
	public static void renderGrid() {
		for(int i = 0; i<GRID_H; i++) {
			for(int j = 0; j < GRID_W; j++) {
				int tile_index = Arrays.asList(cell_types).indexOf(grid[i][j]);
				int a = WINDOW_H/2 - (TILE_SIZE*GRID_H)/2;
				int b = WINDOW_W/2 - (TILE_SIZE*GRID_W)/2;
				drawTile(tile_index,b+j*TILE_SIZE,a+i*TILE_SIZE);
			}
		}
	}
	static boolean enterWasDown = false;

	static boolean isEnterPressed() {
	    boolean down = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_ENTER) == GLFW.GLFW_PRESS;
	    boolean pressed = down && !enterWasDown;
	    enterWasDown = down;
	    return pressed;
	}
	
	static boolean up_D,down_D,left_D,right_D;
	static void handleArrowKeys(){
		boolean up = GLFW.glfwGetKey(window,  GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS;
		boolean down = GLFW.glfwGetKey(window,  GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS;
		boolean left = GLFW.glfwGetKey(window,  GLFW.GLFW_KEY_LEFT) == GLFW.GLFW_PRESS;
		boolean right = GLFW.glfwGetKey(window,  GLFW.GLFW_KEY_RIGHT) == GLFW.GLFW_PRESS;
		int x = cursor_x;
		int y = cursor_y;
		if(up && !up_D) y--;
		if(down && !down_D) y++;
		if(left && !left_D) x--;
		if(right && !right_D) x++;
		cursor_x = x;
		cursor_y = y;
		up_D = up;down_D = down;left_D = left;right_D = right;
		clampCursor();
		
	}
	static void clampCursor() {
		if(cursor_x>=GRID_W) cursor_x = GRID_W-1;
		if(cursor_y >= GRID_H) cursor_y = GRID_H-1;
		if(cursor_x<0)cursor_x=0;
		if(cursor_y<0)cursor_y=0;
		
	}
	static void drawCursor() {
		
		int a = WINDOW_H/2 - (TILE_SIZE*GRID_H)/2;
		int b = WINDOW_W/2 - (TILE_SIZE*GRID_W)/2;
		int x = b + cursor_x*TILE_SIZE;
		int y = a + cursor_y*TILE_SIZE;
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, cursor_tex);
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glTexCoord2d(0, 0);//top_left
		GL11.glVertex2f(x, y);
		GL11.glTexCoord2d(1, 0);//top_right
		GL11.glVertex2f(x+TILE_SIZE,y);
		GL11.glTexCoord2d(1,1);//bottom_right
		GL11.glVertex2f(x+TILE_SIZE, y+TILE_SIZE);
		GL11.glTexCoord2d(0, 1);//bottom_left
		GL11.glVertex2f(x, y+TILE_SIZE);
	    GL11.glEnd();
	    GL11.glBindTexture(GL11.GL_TEXTURE_2D, tileset);
		
	}
	//empty,wall,user,enemy,spore,bomb
	//0-1-2-3-4-5
	static boolean is0d, is1d,is2d,is3d;
	static int prev_x, prev_y;
	static void handleKeys() {
		prev_x = cursor_x;
		prev_y = cursor_y;
		boolean is1 = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_1) == 1;
		boolean is0 = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_0) == 1;
		boolean is2 = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_2) == 1;
		boolean is3 = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_3) == 1;
		int idx = Arrays.asList(cell_types).indexOf(grid[cursor_y][cursor_x]);
		if(is1 && !is1d && cell_left > 0 && idx==0) {idx = 2;cell_left--;}
		if(is2 && !is2d && spores_left > 0 && idx==0) {idx = 4;spores_left--;}
		if(is3 && !is3d && bombs_left > 0 && idx ==0) {idx = 5;bombs_left--;}
		if(is0 && !is0d && idx!= 1) {
			int id_old = idx;
			idx = 0;
			switch(id_old) {
			case 2: cell_left++;break;
			case 4: spores_left++;break;
			case 5: bombs_left++;break;
			default:break;
			}
		}
		is1d = is1;
		is2d = is2;
		is3d = is3;
		grid[cursor_y][cursor_x] = cell_types[idx];
		
	}
	public static boolean isClose(Cell type, int x, int y, int rad) {
		int[][] cells_to_check = Methods.circle(x, y, rad);
		//if(!Methods.inGrid(x, y)) return false;
		for(int i = 0; i< cells_to_check.length;i++) {
			
			int c_x = cells_to_check[i][0];
			int c_y = cells_to_check[i][1];
			if(!Methods.inGrid(c_x, c_y)) continue;
			if(grid[c_y][c_x] == type) return true;
		}
		return false;
	}
	public static void cellSelection() {
		writeText("CELL SELECTION", 716, 10, 2.0f);
		writeText("CELLS:\n\n [1] \u0000 - "+cell_left+"\n [2] \u0002 - "+spores_left+"\n [3] \u0003 - "+bombs_left, 20, 160, 2.0f);
		writeText("Press 1 to place your cells, press 2 to place a spore and press 3 to place a bomb. Press 0 to clear\na cell.",10,60,1.0f);
		handleArrowKeys();
		//if(prev_y!=cursor_y || cursor_x != prev_x)
		drawCursor();
		handleKeys();
		if(isEnterPressed()) {
			
			ArrayList<Integer[]> nominees = new ArrayList<>();
			int HIGH = 3;
			int MID = 2;
			int LOW = 1;
			for (int i = 0; i < GRID_H; i++) {
				for (int j = 0; j < GRID_W; j++) {
					int score = 0;
					Integer[] data = new Integer[3];
					if (grid[i][j] != empty) continue;
					if (isClose(user,j,i,3)) score -= MID;
					if (isClose(bomb,j,i,3)) score -= HIGH;
					if (isClose(spore,j,i,3)) score += LOW;
					if (isClose(enemy,j,i,3)) score += MID;
					data[0] = i;data[1]=j;data[2]=score; //y,x,score or row,col,score
					nominees.add(data);
				}
			}
			nominees.sort((a,b) -> Integer.compare(b[2], a[2]));
			for(int i =0;i<8;i++) {
				Integer[] datum = nominees.get(i);
				grid[datum[0]][datum[1]]=enemy;
			}
			startNano = System.nanoTime();
			state = GameStates.PLAYING;
		}
		
	}
	
	public static void writeText(String text, int x, int y, float scale) {
	    final int GLYPH_SIZE = 16;
	    final int GRID = 10;
	    final float STEP = 1.0f / GRID;
	    final float lineHeight = GLYPH_SIZE * scale;

	    GL11.glBindTexture(GL11.GL_TEXTURE_2D, font);
	    GL11.glBegin(GL11.GL_QUADS);

	    float cx = x;
	    float cy = y;
	    float s = GLYPH_SIZE * scale;

	    for (int i = 0; i < text.length(); i++) {
	        char ch = text.charAt(i);
	        
	        if (ch == '\n') {
	            cx = x;
	            cy += lineHeight;
	            continue;
	        }

	        int c_id = ch - 32;
	        switch(ch) {
	        
	        case '\u0000': c_id = 95;break;
	        case '\u0001': c_id = 96;break;
	        case '\u0002': c_id = 97;break;
	        case '\u0003': c_id = 98;break;
	        default:break;
	        
	        }
	        if (c_id < 0 || c_id >= GRID * GRID) continue;

	        float tx = (c_id % GRID) * STEP;
	        float ty = (c_id / GRID) * STEP;

	        GL11.glTexCoord2f(tx, ty);
	        GL11.glVertex2f(cx, cy);

	        GL11.glTexCoord2f(tx + STEP, ty);
	        GL11.glVertex2f(cx + s, cy);

	        GL11.glTexCoord2f(tx + STEP, ty + STEP);
	        GL11.glVertex2f(cx + s, cy + s);

	        GL11.glTexCoord2f(tx, ty + STEP);
	        GL11.glVertex2f(cx, cy + s);

	        cx += s;
	    }

	    GL11.glEnd();
	    GL11.glBindTexture(GL11.GL_TEXTURE_2D, tileset);
	}

	public static void gameOver() {
		int my_count = Methods.getCount(grid, user);
		int e_count = Methods.getCount(grid, enemy);
		int t = my_count+e_count;
		String tx = (my_count>e_count)?"YOU WIN! :)":"YOU LOSE! :(";
		writeText(tx,(WINDOW_W-(tx.length()*80))/2, 20, 5.0f);
		writeText("\u0000Your count: "+my_count+"/"+t, 20, 140, 2.0f);
		writeText("\u0001Enemy's count: "+e_count+"/"+t, 20, 180, 2.0f);
	}	
	
	
}

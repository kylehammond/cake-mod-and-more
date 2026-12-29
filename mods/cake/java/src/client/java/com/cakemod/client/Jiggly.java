package com.cakemod.client;

/** Something that wobbles like jelly. JigglyPlayerMixin adds this to every player you can see. */
public interface Jiggly {
	/** How stretched the body is: 0 is normal, 0.2 is 20% taller, -0.2 is 20% squashed. */
	float cakemod$getStretch(float partialTicks);
}

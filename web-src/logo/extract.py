import numpy as np
from PIL import Image
from scipy import ndimage as ndi
im=Image.open('/mnt/user-data/attachments/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/df52f021-image.png').convert('RGBA')
a=np.array(im).astype(float)
rgb=a[...,:3]; al=a[...,3]/255
chroma=rgb.max(-1)-rgb.min(-1); br=rgb.mean(-1)
logo=(al>0.5)&((chroma>30)|(br<170))
logo=ndi.binary_closing(logo,iterations=1)
# tile mask: opaque pixels not logo
tile=(al>0.5)&~logo
print('logo bbox',np.argwhere(logo).min(0),np.argwhere(logo).max(0))
ys,xs=np.where(tile);print('tile bbox',ys.min(),ys.max(),xs.min(),xs.max())
lab,n=ndi.label(ndi.binary_dilation(logo,iterations=6));print('components',n)
for i in range(1,n+1):
    yy,xx=np.where((lab==i)&logo);print(i,len(yy),yy.min(),yy.max(),xx.min(),xx.max())
np.save('logo_mask.npy',logo);np.save('lab.npy',lab)

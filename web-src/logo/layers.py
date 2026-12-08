import numpy as np
from PIL import Image
from scipy import ndimage as ndi
im=Image.open('/mnt/user-data/attachments/f4a143b1-c05e-5e9f-8a14-b8b7f56afe77/df52f021-image.png').convert('RGBA')
a=np.array(im).astype(float); rgb=a[...,:3]
logo=np.load('logo_mask.npy'); lab=np.load('lab.npy')
keep=np.zeros_like(logo)
for i in (1,2,13,14): keep|=(lab==i)&logo
core=ndi.binary_erosion(keep,iterations=2)
# decontaminate: edge colour from nearest core pixel
idx=ndi.distance_transform_edt(~core,return_distances=False,return_indices=True)
col=rgb[idx[0],idx[1]]
# soft alpha: blur of mask
alpha=ndi.gaussian_filter(keep.astype(float),0.8)
alpha=np.clip((alpha-0.15)/0.7,0,1)
alpha*=ndi.binary_dilation(keep,iterations=2)
def make(mask_comp):
    m=np.zeros_like(keep)
    for i in mask_comp: m|=(lab==i)
    m=ndi.binary_dilation(m,iterations=3)  # region owning pixels
    al=alpha*m
    out=np.dstack([col,al*255]).astype(np.uint8)
    return Image.fromarray(out,'RGBA')
full=Image.fromarray(np.dstack([col,alpha*255]).astype(np.uint8),'RGBA')
box=(452,128,944,920)
full.crop(box).save('logo_full.png')
top=make([2]); body=make([1,13,14])
# body must not include top's pixels where they overlap: subtract
tm=np.array(top)[...,3]>0
b=np.array(body); 
top.crop(box).save('layer_top.png'); body.crop(box).save('layer_body.png')
print(full.crop(box).size)
# gradient samples
for n,(x,y) in {'tl':(330,400),'tr':(1060,400),'bl':(330,1100),'br':(1060,1100),'c':(700,1090),'top':(700,360)}.items(): print(n,a[y,x][:3])

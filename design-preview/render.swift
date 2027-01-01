import AppKit
import Foundation

let scale: CGFloat = 3
func color(_ hex: UInt32) -> NSColor {
    NSColor(calibratedRed: CGFloat((hex >> 16) & 255)/255, green: CGFloat((hex >> 8) & 255)/255, blue: CGFloat(hex & 255)/255, alpha: 1)
}
func rect(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, _ r: CGFloat, _ c: NSColor, stroke: NSColor? = nil) {
    let p = NSBezierPath(roundedRect: NSRect(x:x,y:y,width:w,height:h), xRadius:r,yRadius:r)
    c.setFill(); p.fill()
    if let s = stroke { s.setStroke(); p.lineWidth = 1; p.stroke() }
}
func label(_ s: String, _ x: CGFloat, _ y: CGFloat, _ size: CGFloat, _ c: NSColor, _ weight: NSFont.Weight = .regular, center: Bool = false, width: CGFloat = 0) {
    let a: [NSAttributedString.Key: Any] = [.font:NSFont.systemFont(ofSize:size,weight:weight), .foregroundColor:c]
    let t = NSAttributedString(string:s,attributes:a)
    let dx = center ? (width-t.size().width)/2 : 0
    t.draw(at:NSPoint(x:x+dx,y:y))
}
func path(_ pts: [(CGFloat,CGFloat)], _ c: NSColor, _ width: CGFloat = 1.7, close: Bool = false) {
    guard let first = pts.first else { return }
    let p = NSBezierPath(); p.move(to:NSPoint(x:first.0,y:first.1))
    for q in pts.dropFirst() { p.line(to:NSPoint(x:q.0,y:q.1)) }
    if close { p.close() }
    p.lineWidth = width; p.lineCapStyle = .round; p.lineJoinStyle = .round; c.setStroke(); p.stroke()
}
func circle(_ x: CGFloat,_ y: CGFloat,_ r: CGFloat,_ c: NSColor,_ fill: Bool = false) {
    let p = NSBezierPath(ovalIn:NSRect(x:x-r,y:y-r,width:2*r,height:2*r))
    if fill { c.setFill(); p.fill() } else { c.setStroke(); p.lineWidth=1.7; p.stroke() }
}
func icon(_ name: String, _ x: CGFloat, _ y: CGFloat, _ c: NSColor) {
    func l(_ a: [(CGFloat,CGFloat)]) { path(a.map{(x+$0.0,y+$0.1)},c) }
    switch name {
    case "book":
        l([(2,4),(6,3),(11,6),(16,3),(20,4),(20,17),(16,16),(11,19),(6,16),(2,17),(2,4)])
        l([(11,6),(11,19)])
    case "home":
        l([(2,10),(11,3),(20,10),(20,19),(14,19),(14,13),(8,13),(8,19),(2,19),(2,10)])
    case "progress":
        l([(4,19),(4,14)]); l([(9,19),(9,9)]); l([(14,19),(14,4)]); l([(19,19),(19,11)])
    case "search":
        circle(x+9,y+9,6,c); l([(14,14),(20,20)])
    case "arrow":
        l([(3,11),(19,11),(13,5)]); l([(19,11),(13,17)])
    case "chevron":
        l([(8,5),(14,11),(8,17)])
    case "pin":
        circle(x+11,y+8,5,c); circle(x+11,y+8,1.5,c)
        l([(6,9),(11,18),(16,9)])
    case "moon":
        let p=NSBezierPath(); p.move(to:NSPoint(x:x+17,y:y+15))
        p.curve(to:NSPoint(x:x+8,y:y+3),controlPoint1:NSPoint(x:x+5,y:y+22),controlPoint2:NSPoint(x:x+1,y:y+8))
        p.curve(to:NSPoint(x:x+17,y:y+15),controlPoint1:NSPoint(x:x+5,y:y+11),controlPoint2:NSPoint(x:x+11,y:y+17))
        c.setStroke();p.lineWidth=1.7;p.stroke()
    default:
        circle(x+11,y+11,4,c)
        for i in 0..<8 {
            let a=CGFloat(i)*CGFloat.pi/4
            path([(x+11+7*cos(a),y+11+7*sin(a)),(x+11+10*cos(a),y+11+10*sin(a))],c)
        }
    }
}
func render(_ dark: Bool) {
    let bitmap = NSBitmapImageRep(bitmapDataPlanes:nil,pixelsWide:1170,pixelsHigh:2532,bitsPerSample:8,samplesPerPixel:4,hasAlpha:true,isPlanar:false,colorSpaceName:.deviceRGB,bytesPerRow:0,bitsPerPixel:0)!
    let context = NSGraphicsContext(bitmapImageRep:bitmap)!
    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current=context
    let cg=context.cgContext
    cg.translateBy(x:0,y:2532); cg.scaleBy(x:scale,y:-scale)
    NSGraphicsContext.current=NSGraphicsContext(cgContext:cg,flipped:true)
    let bg=color(dark ? 0x12221d : 0xf8f6ef), ink=color(dark ? 0xeef3e9 : 0x182b25)
    let muted=color(dark ? 0xadbfaf : 0x53675e), surface=color(dark ? 0x1c3028 : 0xfffdf8)
    let line=color(dark ? 0x344b40 : 0xdedfd5), sage=color(dark ? 0x29483a : 0xdcebe3)
    let green=color(dark ? 0xa6ddbd : 0x075e4b), gold=color(0xe7d3a0)
    rect(0,0,390,844,0,bg)
    label("10:24",23,6,13,ink,.semibold)
    for i in 0..<3 { rect(319+CGFloat(i)*4,19-CGFloat(i+1)*3,3,CGFloat(i+1)*3,1,ink) }
    path([(335,12),(339,9),(343,9),(347,12)],ink,1.5)
    path([(338,15),(341,12),(344,15)],ink,1.5)
    rect(353,9,17,9,2,ink);rect(371,12,2,3,1,ink)
    rect(20,43,36,36,12,color(0x075e4b))
    icon("book",27,50,color(0xf5e7b8));label("AyatKita",66,45,24,ink,.bold)
    rect(330,41,40,40,20,surface,stroke:line);icon(dark ? "sun" : "moon",339,50,ink)
    rect(20,98,350,259,26,color(dark ? 0x124333 : 0x075644))
    cg.saveGState(); let clip=NSBezierPath(roundedRect:NSRect(x:20,y:98,width:350,height:259),xRadius:26,yRadius:26);clip.addClip()
    let pattern=color(dark ? 0x365e49 : 0x36755c)
    for row in 0..<4 { for col in 0..<4 {
        let x=268+CGFloat(col)*27, y=91+CGFloat(row)*27
        path([(x+13,y),(x+17,y+9),(x+26,y+13),(x+17,y+17),(x+13,y+26),(x+9,y+17),(x,y+13),(x+9,y+9),(x+13,y)],pattern,0.7)
        path([(x+4,y+4),(x+22,y+4),(x+22,y+22),(x+4,y+22),(x+4,y+4)],pattern,0.6)
    }}
    cg.restoreGState()
    let white=color(0xfffdf1), pale=color(0xd4e8dc)
    label("JADWAL SALAT",39,116,11,gold,.bold)
    icon("pin",37,137,pale);label("Jakarta, Indonesia",59,139,13,pale)
    label("Dzuhur",39,163,31,white,.bold)
    label("Salat berikutnya · 12:01",40,203,13,pale)
    rect(39,231,312,1,0,color(0x397460))
    let names=["Subuh","Dzuhur","Ashar","Magrib","Isya"]
    let times=["04:22","12:01","15:26","18:12","19:25"]
    for i in 0..<5 {
        let x=39+CGFloat(i)*62.4
        if i==1 { rect(x,243,60,48,12,color(0xdcebe3)) }
        let t=i==1 ? color(0x164a37) : white
        label(names[i],x,249,10,t,.medium,center:true,width:60)
        label(times[i],x,264,15,t,.bold,center:true,width:60)
    }
    label("Pengingat salat",39,310,12,pale,.medium)
    rect(315,309,36,21,11,color(0xdcebe3));circle(340,319.5,7.5,color(0x075e4b),true)
    label("Cari surat",20,382,20,ink,.bold)
    label("Temukan surat yang ingin kamu baca.",20,410,13,muted)
    rect(20,438,350,54,17,surface,stroke:line)
    icon("search",34,454,muted);label("Nama atau kata kunci",65,455,14,muted)
    rect(324,445,39,39,12,green);icon("arrow",333,453,bg)
    rect(20,511,350,68,20,sage,stroke:line)
    rect(35,525,40,40,13,surface);icon("book",44,534,green)
    label("Jelajahi Surah",87,527,15,ink,.bold)
    label("114 surat Al-Qur’an",87,548,12,muted)
    icon("chevron",333,534,green)
    rect(0,752,390,92,0,surface);rect(0,752,390,1,0,line)
    for (i,item) in ["Home","Surah","Progres"].enumerated() {
        let cx=65+CGFloat(i)*130, tint=i==0 ? green : muted
        if i==0 { rect(cx-26,761,52,30,15,sage) }
        icon(["home","book","progress"][i],cx-11,765,tint)
        label(item,cx-50,796,11,tint,.semibold,center:true,width:100)
    }
    rect(141,834,108,4,2,ink)
    NSGraphicsContext.restoreGraphicsState()
    let data=bitmap.representation(using:.png,properties:[:])!
    let url=URL(fileURLWithPath:CommandLine.arguments[1]).appendingPathComponent(dark ? "home-dark.png" : "home-light.png")
    try! data.write(to:url)
}
render(false);render(true)

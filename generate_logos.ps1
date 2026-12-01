Add-Type -AssemblyName System.Drawing

$srcPath = "C:\Users\User\.gemini\antigravity\brain\dafcc30a-fef2-497b-a7cb-bede145f41cc\.user_uploaded\media_1795621280758_46ba7a11.jpg"
$resPath = "C:\Users\User\AndroidStudioProjects\MagangLog\app\src\main\res"

$src = [System.Drawing.Image]::FromFile($srcPath)

function ResizeAndSave($img, $w, $h, $dest) {
    $bmp = New-Object System.Drawing.Bitmap($w, $h)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.DrawImage($img, 0, 0, $w, $h)
    $bmp.Save($dest, [System.Drawing.Imaging.ImageFormat]::Png)
    $g.Dispose()
    $bmp.Dispose()
}

# 1. Save standard high-res logo in drawable
ResizeAndSave $src 512 512 "$resPath\drawable\logo_maganglog.png"
ResizeAndSave $src 256 256 "$resPath\drawable\ic_maganglog_app.png"

# 2. Save launcher mipmaps
$densities = @{
    "mipmap-mdpi" = 48
    "mipmap-hdpi" = 72
    "mipmap-xhdpi" = 96
    "mipmap-xxhdpi" = 144
    "mipmap-xxxhdpi" = 192
}

foreach ($folder in $densities.Keys) {
    $size = $densities[$folder]
    $dir = Join-Path $resPath $folder
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir | Out-Null }
    
    ResizeAndSave $src $size $size (Join-Path $dir "ic_launcher.png")
    ResizeAndSave $src $size $size (Join-Path $dir "ic_launcher_round.png")
}

$src.Dispose()
Write-Host "All icons generated successfully!"

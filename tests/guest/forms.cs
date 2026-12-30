// A WinForms window and a WPF window, driven from within: do controls act, and are pixels where they belong?
using System;
using System.Drawing;
using System.Windows.Forms;
using System.Windows.Threading;
using W = System.Windows;
using C = System.Windows.Controls;
using M = System.Windows.Media;

static class Program {
    static string Name(System.Drawing.Color c) { return c.R > 200 && c.G < 60 && c.B < 60 ? "red" : c.G > 200 && c.R < 60 && c.B < 60 ? "green" : c.ToString(); }

    static string At(int x, int y) {
        using (var b = new Bitmap(1, 1))
        using (var g = Graphics.FromImage(b)) {
            g.CopyFromScreen(x, y, 0, 0, b.Size);
            return Name(b.GetPixel(0, 0));
        }
    }

    static void Forms() {
        var f = new Form { Text = "Forms", StartPosition = FormStartPosition.Manual, Location = new Point(40, 40), ClientSize = new Size(300, 200) };
        var list = new ListBox { Location = new Point(10, 10), Size = new Size(120, 80) };
        var box = new TextBox { Location = new Point(10, 100), Width = 120, Text = "typed" };
        var button = new Button { Location = new Point(10, 140), Text = "Add" };
        var red = new Panel { Location = new Point(160, 10), Size = new Size(100, 100), BackColor = System.Drawing.Color.Red };
        button.Click += (s, e) => list.Items.Add(box.Text);
        f.Controls.AddRange(new Control[] { list, box, button, red });
        var timer = new Timer { Interval = 1500 };
        timer.Tick += (s, e) => {
            timer.Stop();
            button.PerformClick();
            Console.WriteLine("forms: {0} item, {1}, panel {2}", list.Items.Count, list.Items[0], At(f.PointToScreen(new Point(210, 60)).X, f.PointToScreen(new Point(210, 60)).Y));
            f.Close();
        };
        timer.Start();
        Application.Run(f);
    }

    static void Wpf() {
        var w = new W.Window { Title = "WPF", Left = 60, Top = 60, Width = 360, Height = 260, WindowStartupLocation = W.WindowStartupLocation.Manual };
        var text = new C.TextBlock { Text = "before", FontSize = 20 };
        var button = new C.Button { Content = "Change" };
        var green = new W.Shapes.Rectangle { Height = 100, Fill = M.Brushes.Lime };
        button.Click += (s, e) => text.Text = "after";
        var panel = new C.StackPanel();
        panel.Children.Add(text);
        panel.Children.Add(button);
        panel.Children.Add(green);
        w.Content = panel;
        var timer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(3) };
        timer.Tick += (s, e) => {
            timer.Stop();
            button.RaiseEvent(new W.RoutedEventArgs(C.Primitives.ButtonBase.ClickEvent));
            var p = green.PointToScreen(new W.Point(50, 50));
            Console.WriteLine("wpf: {0}, laid out {1}, rectangle {2}", text.Text, text.ActualHeight > 10, At((int)p.X, (int)p.Y));
            w.Close();
        };
        timer.Start();
        new W.Application().Run(w);
    }

    [STAThread]
    static void Main() {
        Forms();
        Wpf();
    }
}
